package repository

import (
	"context"
	"fmt"
	"time"

	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/project/library/metrics"
)

func StartTableRowCountMetrics(ctx context.Context, dbPool *pgxpool.Pool, tables []string, interval time.Duration) {
	ticker := time.NewTicker(interval)
	go func() {
		for {
			select {
			case <-ctx.Done():
				ticker.Stop()
				return
			case <-ticker.C:
				for _, tbl := range tables {
					var count int64
					q := fmt.Sprintf("SELECT COUNT(*) FROM %s", tbl)
					row := dbPool.QueryRow(ctx, q)
					if err := row.Scan(&count); err != nil {
						continue
					}
					metrics.DBTableNumRows.WithLabelValues(tbl).Set(float64(count))
				}
			}
		}
	}()
}
