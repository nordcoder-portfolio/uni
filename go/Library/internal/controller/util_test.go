package controller

import (
	"errors"
	"fmt"
	"testing"

	"github.com/project/library/internal/entity"
	"github.com/stretchr/testify/require"
	"google.golang.org/grpc/codes"
	"google.golang.org/grpc/status"
)

func TestConvertErr(t *testing.T) {
	t.Parallel()

	impl := &implementation{}

	tests := []struct {
		name        string
		inputErr    error
		wantCode    codes.Code
		wantMessage string
	}{
		{
			name:        "author not found",
			inputErr:    entity.ErrAuthorNotFound,
			wantCode:    codes.NotFound,
			wantMessage: entity.ErrAuthorNotFound.Error(),
		},
		{
			name:        "book not found",
			inputErr:    entity.ErrBookNotFound,
			wantCode:    codes.NotFound,
			wantMessage: entity.ErrBookNotFound.Error(),
		},
		{
			name:        "wrapped author not found",
			inputErr:    fmt.Errorf("wrap: %w", entity.ErrAuthorNotFound),
			wantCode:    codes.NotFound,
			wantMessage: fmt.Errorf("wrap: %w", entity.ErrAuthorNotFound).Error(),
		},
		{
			name:        "wrapped book not found",
			inputErr:    fmt.Errorf("oops: %w", entity.ErrBookNotFound),
			wantCode:    codes.NotFound,
			wantMessage: fmt.Errorf("oops: %w", entity.ErrBookNotFound).Error(),
		},
		{
			name:        "other error",
			inputErr:    errors.New("something went wrong"),
			wantCode:    codes.Internal,
			wantMessage: "something went wrong",
		},
	}

	for _, tc := range tests {
		tc := tc
		t.Run(tc.name, func(t *testing.T) {
			t.Parallel()

			err := impl.convertErr(tc.inputErr)
			st, ok := status.FromError(err)
			require.True(t, ok, "expected a gRPC status error")
			require.Equal(t, tc.wantCode, st.Code())
			require.Equal(t, tc.wantMessage, st.Message())
		})
	}
}
