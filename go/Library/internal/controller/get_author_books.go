package controller

import (
	"github.com/project/library/generated/api/library"
	"go.opentelemetry.io/otel/attribute"
	"go.opentelemetry.io/otel/trace"
	"go.uber.org/zap"
	"google.golang.org/grpc/codes"
	"google.golang.org/grpc/status"
	"google.golang.org/protobuf/types/known/timestamppb"
)

func (i *implementation) GetAuthorBooks(req *library.GetAuthorBooksRequest, stream library.Library_GetAuthorBooksServer) error {
	ctx := stream.Context()
	span := trace.SpanFromContext(ctx)
	span.SetAttributes(attribute.String("author_id", req.GetAuthorId()))
	spanCtx := span.SpanContext()

	log := i.logger.With(
		zap.String("trace_id", spanCtx.TraceID().String()),
		zap.String("span_id", spanCtx.SpanID().String()),
		zap.String("section", "controller"),
		zap.String("author_id", req.GetAuthorId()),
	)

	log.Info("executing GetAuthorBooks")

	if err := req.ValidateAll(); err != nil {
		log.Warn("invalid data", zap.Error(err))
		span.RecordError(err)
		return status.Error(codes.InvalidArgument, err.Error())
	}

	books, err := i.authorUseCase.GetAuthorBooks(stream.Context(), req.GetAuthorId())
	if err != nil {
		log.Warn("failed to get author books", zap.Error(err))
		span.RecordError(err)
		return status.Error(codes.NotFound, "repository error")
	}

	for _, book := range books {
		err = stream.Send(&library.Book{
			Id:        book.ID,
			Name:      book.Name,
			AuthorId:  book.AuthorsID,
			CreatedAt: timestamppb.New(book.CreatedAt),
			UpdatedAt: timestamppb.New(book.UpdatedAt),
		})
		if err != nil {
			log.Warn("failed to insert record in stream", zap.Error(err))
			span.RecordError(err)
			return i.convertErr(err)
		}
	}

	log.Info("successfully finished GetAuthorBooks")

	return nil
}
