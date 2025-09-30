package controller

import (
	"context"
	"go.opentelemetry.io/otel/attribute"
	"go.opentelemetry.io/otel/trace"

	"go.uber.org/zap"

	"github.com/project/library/generated/api/library"
	"google.golang.org/grpc/codes"
	"google.golang.org/grpc/status"
)

func (i *implementation) ChangeAuthorInfo(ctx context.Context, req *library.ChangeAuthorInfoRequest) (*library.ChangeAuthorInfoResponse, error) {
	span := trace.SpanFromContext(ctx)
	span.SetAttributes(attribute.String("author_id", req.GetId()))
	spanCtx := span.SpanContext()
	defer span.End()

	log := i.logger.With(
		zap.String("trace_id", spanCtx.TraceID().String()),
		zap.String("span_id", spanCtx.SpanID().String()),
		zap.String("section", "controller"),
		zap.String("author_id", req.GetId()))

	log.Info("executing ChangeAuthorInfo")

	if err := req.ValidateAll(); err != nil {
		log.Warn("invalid data", zap.Error(err))
		span.RecordError(err)
		return nil, status.Error(codes.InvalidArgument, err.Error())
	}

	_, err := i.authorUseCase.ChangeAuthorInfo(ctx, req.GetId(), req.GetName())

	if err != nil {
		log.Warn("failed to change author info", zap.Error(err))
		span.RecordError(err)
		return nil, i.convertErr(err)
	}

	log.Info("successfully finished ChangeAuthorInfo")

	return &library.ChangeAuthorInfoResponse{}, nil
}
