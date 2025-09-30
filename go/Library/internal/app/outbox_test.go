package app

import (
	"context"
	"encoding/json"
	"io"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
	"time"

	"github.com/project/library/internal/entity"
	"github.com/project/library/internal/usecase/repository"
)

func TestSend(t *testing.T) {
	t.Parallel()
	tests := []struct {
		name           string
		status         int
		responseBody   string
		expectError    bool
		errorSubstring string
	}{
		{
			name:         "200 OK",
			status:       200,
			responseBody: `{"foo":"bar"}`,
		},
		{
			name:           "500 returns error",
			status:         500,
			responseBody:   "oops",
			expectError:    true,
			errorSubstring: "non-200 response: 500, body: oops",
		},
	}

	for _, tc := range tests {
		tc := tc
		t.Run(tc.name, func(t *testing.T) {
			t.Parallel()
			srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
				w.WriteHeader(tc.status)
				_, _ = w.Write([]byte(tc.responseBody))
			}))
			defer srv.Close()

			client := &http.Client{Timeout: time.Second}
			err := send(context.Background(), client, []byte("payload"), srv.URL)
			if tc.expectError {
				if err == nil {
					t.Fatalf("expected error, got nil")
				}
				if !strings.Contains(err.Error(), tc.errorSubstring) {
					t.Fatalf("error %q does not contain %q", err.Error(), tc.errorSubstring)
				}
			} else if err != nil {
				t.Fatalf("unexpected error: %v", err)
			}
		})
	}
}

func TestAuthorOutboxHandler_Success(t *testing.T) {
	t.Parallel()
	author := entity.Author{ID: "abc-123", Name: "Alice"}
	raw, _ := json.Marshal(author)

	var gotBody []byte
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		gotBody, _ = io.ReadAll(r.Body)
		w.WriteHeader(http.StatusOK)
	}))
	defer srv.Close()

	h := authorOutboxHandler(srv.Client(), srv.URL)
	if err := h(context.Background(), raw); err != nil {
		t.Fatalf("handler returned error: %v", err)
	}
	if string(gotBody) != author.ID {
		t.Fatalf("expected body %q, got %q", author.ID, string(gotBody))
	}
}

func TestBookOutboxHandler_Success(t *testing.T) {
	t.Parallel()
	book := entity.Book{ID: "book-999", Name: "Go in Action"}
	raw, _ := json.Marshal(book)

	var gotBody []byte
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		gotBody, _ = io.ReadAll(r.Body)
		w.WriteHeader(http.StatusOK)
	}))
	defer srv.Close()

	h := bookOutboxHandler(srv.Client(), srv.URL)
	if err := h(context.Background(), raw); err != nil {
		t.Fatalf("handler returned error: %v", err)
	}
	if string(gotBody) != book.ID {
		t.Fatalf("expected body %q, got %q", book.ID, string(gotBody))
	}
}

func TestGlobalOutboxHandler(t *testing.T) {
	t.Parallel()
	var recordedBook, recordedAuthor []byte

	srvBook := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		recordedBook, _ = io.ReadAll(r.Body)
		w.WriteHeader(http.StatusOK)
	}))
	defer srvBook.Close()

	srvAuthor := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		recordedAuthor, _ = io.ReadAll(r.Body)
		w.WriteHeader(http.StatusOK)
	}))
	defer srvAuthor.Close()

	gh := globalOutboxHandler(&http.Client{Timeout: time.Second}, srvBook.URL, srvAuthor.URL)

	hBook, err := gh(repository.OutboxKindBook)
	if err != nil {
		t.Fatalf("expected no error for OutboxKindBook, got %v", err)
	}
	payload := []byte(`{"id":"foo123"}`)
	if err = hBook(context.Background(), payload); err != nil {
		t.Fatalf("book handler error: %v", err)
	}
	if string(recordedBook) != "foo123" {
		t.Fatalf("expected recorded foo123, got %q", recordedBook)
	}

	hAuthor, err := gh(repository.OutboxKindAuthor)
	if err != nil {
		t.Fatalf("expected no error for OutboxKindAuthor, got %v", err)
	}
	payload = []byte(`{"id":"bar321"}`)
	if err := hAuthor(context.Background(), payload); err != nil {
		t.Fatalf("author handler error: %v", err)
	}
	if string(recordedAuthor) != "bar321" {
		t.Fatalf("expected recorded bar321, got %q", recordedAuthor)
	}

	if _, err := gh(repository.OutboxKind(999)); err == nil {
		t.Fatal("expected error for unsupported kind, got nil")
	}
}
