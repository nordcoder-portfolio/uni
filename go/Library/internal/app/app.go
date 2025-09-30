package app

import (
	"context"
	"github.com/exaring/otelpgx"
	"github.com/project/library/metrics"
	"go.opentelemetry.io/contrib/instrumentation/google.golang.org/grpc/otelgrpc"
	"go.opentelemetry.io/otel"
	"go.opentelemetry.io/otel/exporters/jaeger"
	"go.opentelemetry.io/otel/sdk/resource"
	"go.opentelemetry.io/otel/sdk/trace"
	semconv "go.opentelemetry.io/otel/semconv/v1.17.0"
	"google.golang.org/grpc/status"
	"net"
	"net/http"
	"os/signal"
	"strings"
	"syscall"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/project/library/db"

	"github.com/grpc-ecosystem/grpc-gateway/v2/runtime"
	"github.com/project/library/config"
	generated "github.com/project/library/generated/api/library"
	"github.com/project/library/internal/controller"
	"github.com/project/library/internal/usecase/library"
	"github.com/project/library/internal/usecase/repository"
	"go.uber.org/zap"
	"google.golang.org/grpc"
	"google.golang.org/grpc/credentials/insecure"
	"google.golang.org/grpc/reflection"
)

const gracefulShutdownTimeout = 5 * time.Second

func Run(logger *zap.Logger, cfg *config.Config) {
	ctx, cancel := signal.NotifyContext(context.Background(), syscall.SIGINT, syscall.SIGTERM)
	defer cancel()

	shutdown := initTracer(logger, cfg.Observability.JaegerURL)
	defer func() {
		if err := shutdown(ctx); err != nil {
			logger.Error("failed to shutdown tracer provider", zap.Error(err))
		}
	}()

	go metrics.RunMetricsServer(cfg.Observability.MetricsPort)

	poolCfg, err := pgxpool.ParseConfig(cfg.PG.URL)
	if err != nil {
		logger.Fatal("cannot parse pgxpool config", zap.Error(err))
	}

	poolCfg.ConnConfig.Tracer = otelpgx.NewTracer()

	dbPool, err := pgxpool.NewWithConfig(ctx, poolCfg)
	if err != nil {
		logger.Fatal("cannot create pgxpool", zap.Error(err))
	}
	defer dbPool.Close()

	db.SetupPostgres(dbPool, logger)

	repo := repository.NewPostgresRepository(dbPool, logger)
	outboxRepository := repository.NewOutbox(dbPool)

	transactor := repository.NewTransactor(dbPool, logger)
	RunOutbox(ctx, cfg, logger, outboxRepository, transactor)

	useCases := library.New(logger, repo, repo, outboxRepository, transactor)

	ctrl := controller.New(logger, useCases, useCases)

	go runRest(ctx, cfg, logger)
	go runGrpc(cfg, logger, ctrl)

	tables := []string{"author", "book", "outbox"}
	repository.StartTableRowCountMetrics(ctx, dbPool, tables, time.Minute)

	<-ctx.Done()
	time.Sleep(gracefulShutdownTimeout)
}

func initTracer(l *zap.Logger, url string) func(context.Context) error {
	exp, err := jaeger.New(jaeger.WithCollectorEndpoint(jaeger.WithEndpoint(url)))

	if err != nil {
		l.Fatal("can not create jaeger collector", zap.Error(err))
	}

	tp := trace.NewTracerProvider(
		trace.WithBatcher(exp),
		trace.WithResource(resource.NewWithAttributes(
			semconv.SchemaURL,
			semconv.ServiceName("library-service"),
		)),
	)

	otel.SetTracerProvider(tp)

	return tp.Shutdown
}

func runRest(ctx context.Context, cfg *config.Config, logger *zap.Logger) {
	mux := runtime.NewServeMux()
	opts := []grpc.DialOption{grpc.WithTransportCredentials(insecure.NewCredentials())}

	address := "localhost:" + cfg.GRPC.Port
	err := generated.RegisterLibraryHandlerFromEndpoint(ctx, mux, address, opts)

	if err != nil {
		logger.Fatal("can not register grpc gateway", zap.Error(err))
	}

	gatewayPort := ":" + cfg.GRPC.GatewayPort
	logger.Info("gateway listening at port", zap.String("port", gatewayPort))

	if err = http.ListenAndServe(gatewayPort, mux); err != nil {
		logger.Error("gateway listen error", zap.Error(err))
	}
}

func grpcMetricsInterceptor(
	ctx context.Context,
	req interface{},
	info *grpc.UnaryServerInfo,
	handler grpc.UnaryHandler,
) (interface{}, error) {
	start := time.Now()
	resp, err := handler(ctx, req)
	duration := time.Since(start).Seconds()

	parts := strings.Split(info.FullMethod, "/")
	serviceName := ""
	methodName := ""
	if len(parts) == 3 {
		serviceName = parts[1]
		methodName = parts[2]
	}

	codeStr := "OK"
	if err != nil {
		st, _ := status.FromError(err)
		codeStr = st.Code().String()
	}

	metrics.GRPCRequestsTotal.WithLabelValues(serviceName, methodName, codeStr).Inc()
	metrics.GRPCRequestDuration.WithLabelValues(serviceName, methodName).Observe(duration)

	return resp, err
}

func runGrpc(cfg *config.Config, logger *zap.Logger, libraryService generated.LibraryServer) {
	port := ":" + cfg.GRPC.Port

	lis, err := net.Listen("tcp", port)
	if err != nil {
		logger.Fatal("can not open tcp socket", zap.Error(err))
	}

	tp := otel.GetTracerProvider()
	srvHandler := otelgrpc.NewServerHandler(
		otelgrpc.WithTracerProvider(tp),
	)

	s := grpc.NewServer(
		grpc.StatsHandler(srvHandler),
		grpc.UnaryInterceptor(grpcMetricsInterceptor),
	)
	reflection.Register(s)

	generated.RegisterLibraryServer(s, libraryService)

	logger.Info("grpc server listening at port", zap.String("port", port))

	if err = s.Serve(lis); err != nil {
		logger.Error("grpc server listen error", zap.Error(err))
	}
}
