package library

import (
	"context"
	"encoding/json"
	"github.com/project/library/internal/usecase/repository"
	"go.opentelemetry.io/otel/trace"

	"github.com/project/library/internal/entity"
)

func (l *libraryImpl) RegisterAuthor(ctx context.Context, authorName string) (entity.Author, error) {
	span := trace.SpanFromContext(ctx)
	traceID := span.SpanContext().TraceID().String()

	var author entity.Author

	err := l.transactor.WithTx(ctx, func(ctx context.Context) error {
		var txErr error
		author, txErr = l.authorRepository.RegisterAuthor(ctx, entity.Author{
			Name: authorName,
		})

		if txErr != nil {
			return txErr
		}

		serialized, txErr := json.Marshal(author)

		if txErr != nil {
			return txErr
		}

		idempotencyKey := repository.OutboxKindAuthor.String() + "_" + author.ID
		txErr = l.outboxRepository.SendMessage(ctx, idempotencyKey, repository.OutboxKindAuthor, serialized, traceID)

		if txErr != nil {
			return txErr
		}

		return nil
	})

	if err != nil {
		return entity.Author{}, err
	}

	return author, nil
}

func (l *libraryImpl) ChangeAuthorInfo(ctx context.Context, authorID, authorName string) (entity.Author, error) {
	var author entity.Author

	err := l.transactor.WithTx(ctx, func(ctx context.Context) error {
		var txErr error
		author, txErr = l.authorRepository.ChangeAuthorInfoByID(ctx, authorID, authorName)

		if txErr != nil {
			return txErr
		}

		return nil
	})

	if err != nil {
		return entity.Author{}, err
	}

	return author, nil
}

func (l *libraryImpl) GetAuthorBooks(ctx context.Context, authorID string) ([]*entity.Book, error) {
	var books []*entity.Book

	err := l.transactor.WithTx(ctx, func(ctx context.Context) error {
		var txErr error
		books, txErr = l.authorRepository.GetAuthorBooks(ctx, authorID)

		if txErr != nil {
			return txErr
		}

		return nil
	})

	if err != nil {
		return nil, err
	}

	return books, nil
}

func (l *libraryImpl) GetAuthorInfo(ctx context.Context, authorID string) (entity.Author, error) {
	var author entity.Author

	err := l.transactor.WithTx(ctx, func(ctx context.Context) error {
		var txErr error
		author, txErr = l.authorRepository.GetAuthorByID(ctx, authorID)

		if txErr != nil {
			return txErr
		}

		return nil
	})

	if err != nil {
		return entity.Author{}, err
	}

	return author, nil
}
