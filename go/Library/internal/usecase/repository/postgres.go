// repository/postgres.go
package repository

import (
	"context"
	"database/sql"
	"errors"
	"github.com/project/library/metrics"
	"go.opentelemetry.io/otel/trace"
	"time"

	"go.uber.org/zap"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/project/library/internal/entity"
)

var _ BooksRepository = (*postgresRepository)(nil)
var _ AuthorRepository = (*postgresRepository)(nil)

type postgresRepository struct {
	db     *pgxpool.Pool
	logger *zap.Logger
}

func NewPostgresRepository(db *pgxpool.Pool, logger *zap.Logger) *postgresRepository {
	return &postgresRepository{db: db, logger: logger}
}

func mapPgError(err error, notFoundErr error) error {
	if errors.Is(err, pgx.ErrNoRows) {
		return notFoundErr
	}
	return err
}

func (r *postgresRepository) rollback(ctx context.Context, tx pgx.Tx) {
	if err := tx.Rollback(ctx); err != nil {
		r.logger.Error("rollback failed",
			zap.String("trace_id", trace.SpanFromContext(ctx).SpanContext().TraceID().String()),
			zap.String("span_id", trace.SpanFromContext(ctx).SpanContext().SpanID().String()),
			zap.String("section", "postgres"),
			zap.Error(err))
	}
}

func withTxValue[T any](ctx context.Context, r *postgresRepository, fn func(ctx context.Context, tx pgx.Tx) (T, error)) (result T, err error) {
	tx, txErr := extractTx(ctx)
	own := false
	if txErr != nil {
		tx, err = r.db.Begin(ctx)
		if err != nil {
			return
		}
		own = true
	}

	if own {
		defer func() {
			if p := recover(); p != nil {
				r.rollback(ctx, tx)
				panic(p)
			}
		}()
		defer func() {
			if err != nil {
				r.rollback(ctx, tx)
			} else if cerr := tx.Commit(ctx); cerr != nil {
				r.logger.Error("commit failed",
					zap.String("trace_id", trace.SpanFromContext(ctx).SpanContext().TraceID().String()),
					zap.String("span_id", trace.SpanFromContext(ctx).SpanContext().SpanID().String()),
					zap.String("section", "postgres"),
					zap.Error(cerr))
				err = cerr
			}
		}()
	}

	result, err = fn(ctx, tx)
	return
}

func (r *postgresRepository) RegisterAuthor(
	ctx context.Context,
	author entity.Author,
) (entity.Author, error) {
	return withTxValue(ctx, r, func(ctx context.Context, tx pgx.Tx) (entity.Author, error) {
		const insertAuthor = `
            INSERT INTO author (name)
            VALUES ($1)
            RETURNING id, created_at, updated_at
        `
		if err := tx.QueryRow(ctx, insertAuthor, author.Name).
			Scan(&author.ID, &author.CreatedAt, &author.UpdatedAt); err != nil {
			return entity.Author{}, err
		}

		if len(author.BookIDs) > 0 {
			rows := make([][]interface{}, len(author.BookIDs))
			for i, bid := range author.BookIDs {
				rows[i] = []interface{}{author.ID, bid}
			}
			_, err := tx.CopyFrom(
				ctx,
				pgx.Identifier{"author_book"},
				[]string{"author_id", "book_id"},
				pgx.CopyFromRows(rows),
			)
			if err != nil {
				return entity.Author{}, err
			}
		}

		metrics.DBTableInsertRate.WithLabelValues("author").Inc()

		return author, nil
	})
}

func (r *postgresRepository) GetAuthorByID(
	ctx context.Context,
	id string,
) (entity.Author, error) {
	return withTxValue(ctx, r, func(ctx context.Context, tx pgx.Tx) (entity.Author, error) {
		var author entity.Author
		const qAuthor = `
            SELECT id, name, created_at, updated_at
            FROM author
            WHERE id = $1
        `
		if err := tx.QueryRow(ctx, qAuthor, id).
			Scan(&author.ID, &author.Name, &author.CreatedAt, &author.UpdatedAt); err != nil {
			return entity.Author{}, mapPgError(err, entity.ErrAuthorNotFound)
		}

		const qBooks = `SELECT book_id FROM author_book WHERE author_id = $1`
		rows, err := tx.Query(ctx, qBooks, author.ID)
		if err != nil {
			return entity.Author{}, err
		}
		defer rows.Close()

		for rows.Next() {
			var bid string
			if err := rows.Scan(&bid); err != nil {
				return entity.Author{}, err
			}
			author.BookIDs = append(author.BookIDs, bid)
		}
		if err := rows.Err(); err != nil {
			return entity.Author{}, err
		}

		return author, nil
	})
}

func (r *postgresRepository) ChangeAuthorInfoByID(
	ctx context.Context,
	id, name string,
) (entity.Author, error) {
	return withTxValue(ctx, r, func(ctx context.Context, tx pgx.Tx) (entity.Author, error) {
		const q = `
			UPDATE author
			SET name = $1
			WHERE id = $2
			RETURNING id, name, created_at, updated_at
		`
		var a entity.Author
		err := tx.QueryRow(ctx, q, name, id).
			Scan(&a.ID, &a.Name, &a.CreatedAt, &a.UpdatedAt)
		if err != nil {
			if errors.Is(err, pgx.ErrNoRows) {
				return entity.Author{}, entity.ErrAuthorNotFound
			}
			return entity.Author{}, err
		}
		return a, nil
	})
}

func (r *postgresRepository) GetAuthorBooks(
	ctx context.Context,
	authorID string,
) ([]*entity.Book, error) {
	return withTxValue(ctx, r, func(ctx context.Context, tx pgx.Tx) ([]*entity.Book, error) {
		const q = `
			SELECT b.id, b.name, b.created_at, b.updated_at
			FROM book b
			JOIN author_book ab ON b.id = ab.book_id
			WHERE ab.author_id = $1
		`
		rows, err := tx.Query(ctx, q, authorID)
		if err != nil {
			return nil, err
		}
		defer rows.Close()

		var books []*entity.Book
		for rows.Next() {
			var b entity.Book
			if err := rows.Scan(&b.ID, &b.Name, &b.CreatedAt, &b.UpdatedAt); err != nil {
				return nil, err
			}
			books = append(books, &b)
		}
		if err := rows.Err(); err != nil {
			return nil, err
		}
		for _, b := range books {
			auths, err := r.getBookAuthorsTx(ctx, tx, b.ID)
			if err != nil {
				return nil, err
			}
			b.AuthorsID = auths
		}
		return books, nil
	})
}

func (r *postgresRepository) AddBook(
	ctx context.Context,
	book entity.Book,
) (entity.Book, error) {
	return withTxValue(ctx, r, func(ctx context.Context, tx pgx.Tx) (entity.Book, error) {
		const insertBook = `
            INSERT INTO book (name)
            VALUES ($1)
            RETURNING id, created_at, updated_at
        `
		if err := tx.QueryRow(ctx, insertBook, book.Name).
			Scan(&book.ID, &book.CreatedAt, &book.UpdatedAt); err != nil {
			return entity.Book{}, err
		}
		if err := r.areAuthorsExistTx(ctx, tx, book.AuthorsID); err != nil {
			return entity.Book{}, entity.ErrAuthorNotFound
		}
		if len(book.AuthorsID) > 0 {
			rows := make([][]interface{}, len(book.AuthorsID))
			for i, aid := range book.AuthorsID {
				rows[i] = []interface{}{aid, book.ID}
			}
			_, err := tx.CopyFrom(
				ctx,
				pgx.Identifier{"author_book"},
				[]string{"author_id", "book_id"},
				pgx.CopyFromRows(rows),
			)
			if err != nil {
				return entity.Book{}, err
			}
		}

		metrics.DBTableInsertRate.WithLabelValues("book").Inc()
		return book, nil
	})
}

func (r *postgresRepository) GetBookByID(
	ctx context.Context,
	bookID string,
) (entity.Book, error) {
	return withTxValue(ctx, r, func(ctx context.Context, tx pgx.Tx) (entity.Book, error) {
		const q = `
			SELECT b.id, b.name, b.created_at, b.updated_at, ab.author_id
			FROM book b
			LEFT JOIN author_book ab ON b.id = ab.book_id
			WHERE b.id = $1
		`
		rows, err := tx.Query(ctx, q, bookID)
		if err != nil {
			return entity.Book{}, err
		}
		defer rows.Close()

		var b entity.Book
		first := true
		for rows.Next() {
			var aid sql.NullString
			if first {
				if err := rows.Scan(&b.ID, &b.Name, &b.CreatedAt, &b.UpdatedAt, &aid); err != nil {
					return entity.Book{}, err
				}
				first = false
			} else {
				if err := rows.Scan(new(string), new(string), new(time.Time), new(time.Time), &aid); err != nil {
					return entity.Book{}, err
				}
			}
			if aid.Valid {
				b.AuthorsID = append(b.AuthorsID, aid.String)
			}
		}
		if err := rows.Err(); err != nil {
			return entity.Book{}, err
		}
		if first {
			return entity.Book{}, entity.ErrBookNotFound
		}
		return b, nil
	})
}

func (r *postgresRepository) UpdateBookInfoByID(
	ctx context.Context,
	bookID, newName string,
	authorIDs []string,
) (entity.Book, error) {
	return withTxValue(ctx, r, func(ctx context.Context, tx pgx.Tx) (entity.Book, error) {
		const updBook = `
            UPDATE book
            SET name = $1
            WHERE id = $2
            RETURNING id, name, created_at, updated_at
        `
		var b entity.Book
		if err := tx.QueryRow(ctx, updBook, newName, bookID).
			Scan(&b.ID, &b.Name, &b.CreatedAt, &b.UpdatedAt); err != nil {
			return entity.Book{}, mapPgError(err, entity.ErrBookNotFound)
		}

		if _, err := tx.Exec(ctx, `DELETE FROM author_book WHERE book_id = $1`, bookID); err != nil {
			return entity.Book{}, err
		}
		if err := r.areAuthorsExistTx(ctx, tx, authorIDs); err != nil {
			return entity.Book{}, entity.ErrAuthorNotFound
		}
		if len(authorIDs) > 0 {
			rows := make([][]interface{}, len(authorIDs))
			for i, aid := range authorIDs {
				rows[i] = []interface{}{aid, b.ID}
			}
			_, err := tx.CopyFrom(
				ctx,
				pgx.Identifier{"author_book"},
				[]string{"author_id", "book_id"},
				pgx.CopyFromRows(rows),
			)
			if err != nil {
				return entity.Book{}, err
			}
		}
		return b, nil
	})
}

func (r *postgresRepository) areAuthorsExistTx(
	ctx context.Context, tx pgx.Tx, authorIDs []string,
) error {
	if len(authorIDs) == 0 {
		return nil
	}
	const q = `SELECT COUNT(*) FROM author WHERE id = ANY($1)`
	var cnt int
	if err := tx.QueryRow(ctx, q, authorIDs).Scan(&cnt); err != nil {
		return err
	}
	if cnt != len(authorIDs) {
		return entity.ErrAuthorNotFound
	}
	return nil
}

func (r *postgresRepository) getBookAuthorsTx(
	ctx context.Context, tx pgx.Tx, bookID string,
) ([]string, error) {
	const q = `SELECT author_id FROM author_book WHERE book_id=$1`
	rows, err := tx.Query(ctx, q, bookID)
	if err != nil {
		return nil, err
	}
	defer rows.Close()

	var authors []string
	for rows.Next() {
		var aid string
		if err := rows.Scan(&aid); err != nil {
			return nil, err
		}
		authors = append(authors, aid)
	}
	return authors, rows.Err()
}
