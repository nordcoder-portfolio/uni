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

func (i *implementation) UpdateBook(ctx context.Context, req *library.UpdateBookRequest) (*library.UpdateBookResponse, error) {
	span := trace.SpanFromContext(ctx)
	spanCtx := span.SpanContext()
	span.SetAttributes(attribute.String("book_id", req.GetId()))

	defer span.End()

	log := i.logger.With(
		zap.String("trace_id", spanCtx.TraceID().String()),
		zap.String("span_id", spanCtx.SpanID().String()),
		zap.String("section", "controller"),
		zap.String("book_id", req.GetId()))

	log.Info("executing UpdateBook")

	if err := req.ValidateAll(); err != nil {
		log.Warn("invalid data", zap.Error(err))
		return nil, status.Error(codes.InvalidArgument, err.Error())
	}

	_, err := i.booksUseCase.UpdateBook(ctx, req.GetId(), req.GetName(), req.GetAuthorId())

	if err != nil {
		log.Warn("failed to update book", zap.Error(err))
		return nil, i.convertErr(err)
	}

	log.Info("successfully finished UpdateBook")

	return &library.UpdateBookResponse{}, nil
}
