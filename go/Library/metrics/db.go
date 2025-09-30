package metrics

import (
	"github.com/prometheus/client_golang/prometheus"
	"github.com/prometheus/client_golang/prometheus/promauto"
)

var (
	DBTableNumRows = promauto.NewGaugeVec(prometheus.GaugeOpts{
		Namespace: namespace,
		Subsystem: "db",
		Name:      "table_num_rows",
		Help:      "Количество записей в таблицах базы",
	}, []string{"table"})

	DBTableInsertRate = promauto.NewCounterVec(prometheus.CounterOpts{
		Namespace: namespace,
		Subsystem: "db",
		Name:      "table_insert_total",
		Help:      "Общее число вставок в каждую таблицу",
	}, []string{"table"})
)
