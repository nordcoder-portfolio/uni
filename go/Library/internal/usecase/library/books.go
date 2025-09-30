package library

import (
	"context"
	"encoding/json"
	"github.com/project/library/internal/usecase/repository"
	"go.opentelemetry.io/otel/trace"

	"github.com/project/library/internal/entity"
)

func (l *libraryImpl) AddBook(ctx context.Context, name string, authorIDs []string) (entity.Book, error) {
	span := trace.SpanFromContext(ctx)
	traceID := span.SpanContext().TraceID().String()

	var book entity.Book

	err := l.transactor.WithTx(ctx, func(ctx context.Context) error {
		var txErr error
		book, txErr = l.booksRepository.AddBook(ctx, entity.Book{
			Name:      name,
			AuthorsID: authorIDs,
		})

		if txErr != nil {
			return txErr
		}

		serialized, txErr := json.Marshal(book)

		if txErr != nil {
			return txErr
		}

		idempotencyKey := repository.OutboxKindBook.String() + "_" + book.ID
		txErr = l.outboxRepository.SendMessage(ctx, idempotencyKey, repository.OutboxKindBook, serialized, traceID)

		if txErr != nil {
			return txErr
		}

		return nil
	})

	if err != nil {
		return entity.Book{}, err
	}

	return book, nil
}

func (l *libraryImpl) GetBook(ctx context.Context, bookID string) (entity.Book, error) {
	var book entity.Book
	err := l.transactor.WithTx(ctx, func(ctx context.Context) error {
		var txErr error
		book, txErr = l.booksRepository.GetBookByID(ctx, bookID)

		if txErr != nil {
			return txErr
		}

		return nil
	})

	if err != nil {
		return entity.Book{}, err
	}

	return book, nil
}

func (l *libraryImpl) UpdateBook(ctx context.Context, bookID, newName string, authorIDs []string) (entity.Book, error) {
	var book entity.Book
	err := l.transactor.WithTx(ctx, func(ctx context.Context) error {
		var txErr error
		book, txErr = l.booksRepository.UpdateBookInfoByID(ctx, bookID, newName, authorIDs)

		if txErr != nil {
			return txErr
		}

		return nil
	})

	if err != nil {
		return entity.Book{}, err
	}

	return book, nil
}
