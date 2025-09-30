package config

import (
	"fmt"
	"net"
	"os"
	"strconv"
	"time"
)

type (
	Config struct {
		GRPC          GRPC          `envPrefix:"GRPC_"`
		PG            PG            `envPrefix:"POSTGRES_"`
		Outbox        Outbox        `envPrefix:"OUTBOX_"`
		Observability Observability `envPrefix:"OBSERVABILITY_"`
	}

	GRPC struct {
		Port        string `env:"PORT" envDefault:"50051"`
		GatewayPort string `env:"GATEWAY_PORT" envDefault:"50052"`
	}

	PG struct {
		URL      string `env:"-"`
		Host     string `env:"HOST"`
		Port     string `env:"PORT"`
		DB       string `env:"DB"`
		User     string `env:"USER"`
		Password string `env:"PASSWORD"`
		MaxConn  string `env:"MAX_CONN"`
	}

	Outbox struct {
		Enabled         bool          `env:"ENABLED"`
		Workers         int           `env:"WORKERS"`
		BatchSize       int           `env:"BATCH_SIZE"`
		WaitTimeMS      time.Duration `env:"WAIT_TIME_MS"`
		InProgressTTLMS time.Duration `env:"IN_PROGRESS_TTL_MS"`
		AuthorSendURL   string        `env:"AUTHOR_SEND_URL"`
		BookSendURL     string        `env:"BOOK_SEND_URL"`
	}

	Observability struct {
		JaegerURL   string `env:"JAEGER_URL"`
		MetricsPort string `env:"METRICS_PORT"`
	}
)

func NewConfig() (*Config, error) {
	var cfg Config

	// --- GRPC ---
	cfg.GRPC.Port = getEnv("GRPC_PORT", "50051")
	cfg.GRPC.GatewayPort = getEnv("GRPC_GATEWAY_PORT", "50052")
	if err := checkPort(cfg.GRPC.Port); err != nil {
		return nil, fmt.Errorf("gRPC port invalid: %w", err)
	}
	if err := checkPort(cfg.GRPC.GatewayPort); err != nil {
		return nil, fmt.Errorf("gateway port invalid: %w", err)
	}

	// --- PostgreSQL ---
	if full := os.Getenv("POSTGRES_URL"); full != "" {
		cfg.PG.URL = full
	} else {
		cfg.PG.Host = requireEnv("POSTGRES_HOST")
		cfg.PG.Port = requireEnv("POSTGRES_PORT")
		cfg.PG.DB = requireEnv("POSTGRES_DB")
		cfg.PG.User = requireEnv("POSTGRES_USER")
		cfg.PG.Password = requireEnv("POSTGRES_PASSWORD")
		cfg.PG.MaxConn = requireEnv("POSTGRES_MAX_CONN")
		hostPort := net.JoinHostPort(cfg.PG.Host, cfg.PG.Port)
		cfg.PG.URL = fmt.Sprintf(
			"postgres://%s:%s@%s/%s?sslmode=disable&pool_max_conns=%s",
			cfg.PG.User,
			cfg.PG.Password,
			hostPort,
			cfg.PG.DB,
			cfg.PG.MaxConn,
		)
	}

	// --- Outbox ---
	cfg.Outbox.Enabled = parseBool(getEnv("OUTBOX_ENABLED", "false"))
	cfg.Outbox.Workers = parseInt(getEnv("OUTBOX_WORKERS", "1"))
	cfg.Outbox.BatchSize = parseInt(getEnv("OUTBOX_BATCH_SIZE", "10"))

	waitRaw := getEnv("OUTBOX_WAIT_TIME_MS", "1000")
	waitDur, err := parseDurationMS(waitRaw)
	if err != nil {
		return nil, fmt.Errorf("cannot parse OUTBOX_WAIT_TIME_MS=%q: %w", waitRaw, err)
	}
	cfg.Outbox.WaitTimeMS = waitDur

	ttlRaw := getEnv("OUTBOX_IN_PROGRESS_TTL_MS", "60000")
	ttlDur, err := parseDurationMS(ttlRaw)
	if err != nil {
		return nil, fmt.Errorf("cannot parse OUTBOX_IN_PROGRESS_TTL_MS=%q: %w", ttlRaw, err)
	}
	cfg.Outbox.InProgressTTLMS = ttlDur

	cfg.Outbox.AuthorSendURL = getEnv("OUTBOX_AUTHOR_SEND_URL", "http://dummy-author:8081/send-author")
	cfg.Outbox.BookSendURL = getEnv("OUTBOX_BOOK_SEND_URL", "http://dummy-book:8082/send-book")

	cfg.Observability.JaegerURL = requireEnv("OBSERVABILITY_JAEGER_URL")
	cfg.Observability.MetricsPort = getEnv("OBSERVABILITY_METRICS_PORT", "9090")

	return &cfg, nil
}

func getEnv(key, def string) string {
	if v := os.Getenv(key); v != "" {
		return v
	}
	return def
}

func requireEnv(key string) string {
	if v := os.Getenv(key); v != "" {
		return v
	}
	panic(fmt.Sprintf("required environment variable %s is not set", key))
}

func parseBool(s string) bool {
	b, err := strconv.ParseBool(s)
	if err != nil {
		return false
	}
	return b
}

func parseInt(s string) int {
	i, err := strconv.Atoi(s)
	if err != nil {
		return 0
	}
	return i
}

func parseDurationMS(raw string) (time.Duration, error) {
	if ms, err := strconv.ParseInt(raw, 10, 64); err == nil {
		return time.Duration(ms) * time.Millisecond, nil
	}
	return time.ParseDuration(raw)
}

func checkPort(port string) error {
	ln, err := net.Listen("tcp", ":"+port)
	if err != nil {
		return fmt.Errorf("port %s unavailable: %w", port, err)
	}
	return ln.Close()
}
