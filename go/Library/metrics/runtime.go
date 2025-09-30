package metrics

import (
	"errors"
	"github.com/prometheus/client_golang/prometheus"
	"github.com/prometheus/client_golang/prometheus/promhttp"
	log "github.com/sirupsen/logrus"
	"net/http"
)

func init() {
	if err := prometheus.Register(prometheus.NewGoCollector()); err != nil {
		var alreadyRegisteredError prometheus.AlreadyRegisteredError
		if !errors.As(err, &alreadyRegisteredError) {
			log.Printf("failed to register GoCollector: %v", err)
		}
	}

	if err := prometheus.Register(prometheus.NewProcessCollector(prometheus.ProcessCollectorOpts{})); err != nil {
		var alreadyRegisteredError prometheus.AlreadyRegisteredError
		if !errors.As(err, &alreadyRegisteredError) {
			log.Printf("failed to register ProcessCollector: %v", err)
		}
	}
}

func RunMetricsServer(port string) {
	http.Handle(
		"/metrics",
		promhttp.Handler(),
	)
	http.ListenAndServe(":"+port, nil)
}
