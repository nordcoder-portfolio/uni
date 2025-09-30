package outbox

import (
	"context"
	"github.com/project/library/metrics"
	"go.opentelemetry.io/otel"
	"go.opentelemetry.io/otel/attribute"
	"go.opentelemetry.io/otel/trace"
	"sync"
	"time"

	"github.com/project/library/config"
	"github.com/project/library/internal/usecase/repository"
	"go.uber.org/zap"
)

type GlobalHandler = func(kind repository.OutboxKind) (KindHandler, error)
type KindHandler = func(ctx context.Context, data []byte) error

type Outbox interface {
	Start(ctx context.Context, workers int, batchSize int, waitTime time.Duration, inProgressTTL time.Duration)
}

var _ Outbox = (*outboxImpl)(nil)

type outboxImpl struct {
	logger           *zap.Logger
	outboxRepository repository.OutboxRepository
	globalHandler    GlobalHandler
	cfg              *config.Config
	transactor       repository.Transactor
}

func New(
	logger *zap.Logger,
	outboxRepository repository.OutboxRepository,
	globalHandler GlobalHandler,
	cfg *config.Config,
	transactor repository.Transactor,
) *outboxImpl {
	return &outboxImpl{
		logger:           logger,
		outboxRepository: outboxRepository,
		globalHandler:    globalHandler,
		cfg:              cfg,
		transactor:       transactor,
	}
}

var tracer = otel.Tracer("library-service")

func (o *outboxImpl) Start(
	ctx context.Context,
	workers int,
	batchSize int,
	waitTime time.Duration,
	inProgressTTL time.Duration,
) {
	wg := new(sync.WaitGroup)

	for workerID := 1; workerID <= workers; workerID++ {
		wg.Add(1)
		go o.worker(ctx, wg, batchSize, waitTime, inProgressTTL)
	}
}

func (o *outboxImpl) worker(
	rootCtx context.Context,
	wg *sync.WaitGroup,
	batchSize int,
	waitTime time.Duration,
	inProgressTTL time.Duration,
) {
	defer wg.Done()

	for {
		time.Sleep(waitTime)

		if !o.cfg.Outbox.Enabled {
			continue
		}

		err := o.transactor.WithTx(rootCtx, func(txCtx context.Context) error {
			messages, err := o.outboxRepository.GetMessages(txCtx, batchSize, inProgressTTL)
			if err != nil {
				o.logger.Error("can not fetch messages from outbox",
					zap.Error(err))
				return err
			}

			successKeys := make([]string, 0, len(messages))

			for _, message := range messages {
				kind := message.Kind.String()
				start := time.Now()

				traceID, parseErr := trace.TraceIDFromHex(message.TraceID)
				if parseErr != nil {
					o.logger.Error("invalid trace_id",
						zap.String("trace_id", message.TraceID),
						zap.Error(parseErr))
				}

				var eventCtx context.Context
				if parseErr == nil {
					parentSC := trace.NewSpanContext(trace.SpanContextConfig{
						TraceID:    traceID,
						SpanID:     trace.SpanID{},
						TraceFlags: trace.FlagsSampled,
						Remote:     true,
					})
					eventCtx = trace.ContextWithRemoteSpanContext(context.Background(), parentSC)
				} else {
					eventCtx = context.Background()
				}

				eventCtx, span := tracer.Start(eventCtx, "ProcessOutboxEvent")
				span.SetAttributes(
					attribute.String("outbox.id", message.IdempotencyKey),
					attribute.String("outbox.kind", message.Kind.String()),
				)

				kindHandler, handlerErr := o.globalHandler(message.Kind)

				duration := time.Since(start).Seconds()
				metrics.OutboxTaskProcessingDuration.WithLabelValues(kind).Observe(duration)

				if handlerErr != nil {
					o.logger.Error("unexpected kind",
						zap.String("trace_id", traceID.String()),
						zap.String("span_id", span.SpanContext().SpanID().String()),
						zap.Error(handlerErr))
					metrics.OutboxTasksFailed.WithLabelValues(kind).Inc()
					span.RecordError(handlerErr)
					span.End()
					continue
				}

				o.logger.Info("outbox worker executing",
					zap.String("trace_id", traceID.String()),
					zap.String("span_id", span.SpanContext().SpanID().String()),
					zap.String("kind", message.Kind.String()),
					zap.String("idempotency_key", message.IdempotencyKey))

				workErr := kindHandler(eventCtx, message.RawData)
				if workErr != nil {
					o.logger.Error("kind error",
						zap.String("trace_id", traceID.String()),
						zap.String("span_id", span.SpanContext().SpanID().String()),
						zap.Error(workErr))
					span.RecordError(workErr)
					span.End()
					continue
				}

				successKeys = append(successKeys, message.IdempotencyKey)
				metrics.OutboxTasksProcessed.WithLabelValues(kind).Inc()
				span.End()
			}

			if len(successKeys) > 0 {
				if markErr := o.outboxRepository.MarkAsProcessed(txCtx, successKeys); markErr != nil {
					o.logger.Error("mark as processed outbox error", zap.Error(markErr))
					return markErr
				}
			}

			return nil
		})

		if err != nil {
			o.logger.Error("worker transaction error", zap.Error(err))
			return
		}
	}
}
