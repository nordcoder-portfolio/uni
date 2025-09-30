package repository_test

import (
	"context"
	"fmt"
	"testing"
	"time"

	"github.com/pashagolub/pgxmock/v2"
	"github.com/project/library/internal/usecase/repository"
	"github.com/stretchr/testify/require"
)

func TestSendMessage(t *testing.T) {
	t.Parallel()

	mock, err := pgxmock.NewPool(
		pgxmock.QueryMatcherOption(pgxmock.QueryMatcherRegexp),
	)
	require.NoError(t, err)
	defer mock.Close()

	repo := repository.NewOutbox(mock)

	key := "id123"
	payload := []byte("hello")
	kind := repository.OutboxKindBook

	mock.ExpectExec(`(?s).*INSERT INTO outbox.*VALUES\s*\(\$1,\s*\$2,.*\$3\).*ON CONFLICT.*DO NOTHING`).
		WithArgs(key, payload, kind).
		WillReturnResult(pgxmock.NewResult("INSERT", 1))

	err = repo.SendMessage(context.Background(), key, kind, payload)
	require.NoError(t, err)
	require.NoError(t, mock.ExpectationsWereMet())
}

func TestGetMessages(t *testing.T) {
	t.Parallel()

	mock, err := pgxmock.NewPool(
		pgxmock.QueryMatcherOption(pgxmock.QueryMatcherRegexp),
	)
	require.NoError(t, err)
	defer mock.Close()

	repo := repository.NewOutbox(mock)

	batchSize := 5
	ttl := 2 * time.Second
	internal := fmt.Sprintf("%d ms", ttl.Milliseconds())

	rows := pgxmock.NewRows([]string{"idempotency_key", "data", "kind"}).
		AddRow("k1", []byte("d1"), repository.OutboxKindBook).
		AddRow("k2", []byte("d2"), repository.OutboxKindAuthor)

	mock.ExpectQuery(`(?s).*UPDATE outbox.*FOR UPDATE SKIP LOCKED.*RETURNING\s+idempotency_key,\s*data,\s*kind;?`).
		WithArgs(internal, batchSize).
		WillReturnRows(rows)

	msgs, err := repo.GetMessages(context.Background(), batchSize, ttl)
	require.NoError(t, err)
	require.Len(t, msgs, 2)
	require.Equal(t, "k1", msgs[0].IdempotencyKey)
	require.Equal(t, []byte("d1"), msgs[0].RawData)
	require.Equal(t, repository.OutboxKindBook, msgs[0].Kind)
	require.NoError(t, mock.ExpectationsWereMet())
}

func TestMarkAsProcessed(t *testing.T) {
	t.Parallel()

	mock, err := pgxmock.NewPool(
		pgxmock.QueryMatcherOption(pgxmock.QueryMatcherRegexp),
	)
	require.NoError(t, err)
	defer mock.Close()

	repo := repository.NewOutbox(mock)

	keys := []string{"k1", "k2"}
	mock.ExpectExec(`(?s).*UPDATE outbox.*SET\s+status\s*=\s*'SUCCESS'.*WHERE\s+idempotency_key\s*=\s*ANY\(\$1\);?`).
		WithArgs(keys).
		WillReturnResult(pgxmock.NewResult("UPDATE", 2))

	err = repo.MarkAsProcessed(context.Background(), keys)
	require.NoError(t, err)
	require.NoError(t, mock.ExpectationsWereMet())
}

func TestMarkAsProcessed_Empty(t *testing.T) {
	t.Parallel()

	mock, err := pgxmock.NewPool(
		pgxmock.QueryMatcherOption(pgxmock.QueryMatcherRegexp),
	)
	require.NoError(t, err)
	defer mock.Close()

	repo := repository.NewOutbox(mock)

	err = repo.MarkAsProcessed(context.Background(), []string{})
	require.NoError(t, err)
	require.NoError(t, mock.ExpectationsWereMet())
}
