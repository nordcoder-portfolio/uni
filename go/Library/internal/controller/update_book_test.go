package controller

import (
	"context"
	"testing"

	"google.golang.org/grpc/codes"
	"google.golang.org/grpc/status"

	"github.com/stretchr/testify/require"
	"go.uber.org/zap"

	"github.com/google/uuid"
	"github.com/project/library/generated/api/library"
	"github.com/project/library/mocks"

	"github.com/project/library/internal/entity"
	"github.com/stretchr/testify/assert"
	"github.com/stretchr/testify/mock"
)

func TestUpdateBookWrongId(t *testing.T) {
	t.Parallel()

	i := &implementation{logger: zap.NewNop()}
	_, err := i.UpdateBook(context.Background(), &library.UpdateBookRequest{Id: "1"})
	assert.Error(t, err)
}

func TestUpdateBook(t *testing.T) {
	t.Parallel()

	mockBooksUseCase := new(mocks.BooksUseCase)

	ctrl := &implementation{
		booksUseCase: mockBooksUseCase,
		logger:       zap.NewNop(),
	}

	id := uuid.NewString()

	req := &library.UpdateBookRequest{
		Id:       id,
		Name:     "Updated Book Name",
		AuthorId: []string{},
	}

	mockBooksUseCase.
		On("UpdateBook", mock.Anything, id, "Updated Book Name", []string{}).
		Return(entity.Book{ID: id, Name: "Updated Book Name", AuthorsID: []string{id}}, nil)

	resp, err := ctrl.UpdateBook(context.Background(), req)

	require.NoError(t, err)
	assert.Equal(t, &library.UpdateBookResponse{}, resp)
}

func TestUpdateBook_UseCaseError(t *testing.T) {
	t.Parallel()

	mockBooksUseCase := new(mocks.BooksUseCase)

	ctrl := &implementation{
		booksUseCase: mockBooksUseCase,
		logger:       zap.NewNop(),
	}

	id := uuid.NewString()

	req := &library.UpdateBookRequest{
		Id:       id,
		Name:     "Updated Book Name",
		AuthorId: []string{},
	}

	mockBooksUseCase.
		On("UpdateBook", mock.Anything, id, "Updated Book Name", []string{}).
		Return(entity.Book{}, entity.ErrBookNotFound)

	resp, err := ctrl.UpdateBook(context.Background(), req)

	require.Nil(t, resp)
	st, ok := status.FromError(err)
	require.True(t, ok, "ожидали gRPC status error")
	assert.Equal(t, codes.NotFound, st.Code())
	assert.Contains(t, st.Message(), entity.ErrBookNotFound.Error())

	mockBooksUseCase.AssertExpectations(t)
}
