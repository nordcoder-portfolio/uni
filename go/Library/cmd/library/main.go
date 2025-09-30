package main

import (
	"os"

	"github.com/project/library/config"
	"github.com/project/library/internal/app"
	log "github.com/sirupsen/logrus"
	"go.uber.org/zap"
	"go.uber.org/zap/zapcore"
)

func fileCore() (zapcore.Core, error) {
	const logFile = "/app/logs/library.log"
	if err := os.MkdirAll("/app/logs", 0755); err != nil {
		return nil, err
	}

	file, err := os.OpenFile(logFile, os.O_CREATE|os.O_WRONLY|os.O_APPEND, 0644)
	if err != nil {
		return nil, err
	}

	fileWS := zapcore.AddSync(file)

	encoderCfg := zap.NewProductionEncoderConfig()
	encoderCfg.EncodeTime = zapcore.ISO8601TimeEncoder
	jsonEncoder := zapcore.NewJSONEncoder(encoderCfg)

	level := zap.NewAtomicLevelAt(zap.InfoLevel)

	return zapcore.NewCore(jsonEncoder, fileWS, level), nil
}

func consoleCore() zapcore.Core {
	consoleWS := zapcore.AddSync(os.Stdout)

	consoleEncoderCfg := zap.NewDevelopmentEncoderConfig()
	consoleEncoderCfg.EncodeTime = zapcore.ISO8601TimeEncoder
	consoleEncoder := zapcore.NewConsoleEncoder(consoleEncoderCfg)

	level := zap.NewAtomicLevelAt(zap.InfoLevel)

	return zapcore.NewCore(consoleEncoder, consoleWS, level)
}

func NewLogger() (*zap.Logger, error) {
	fileC, err := fileCore()
	if err != nil {
		return nil, err
	}

	consoleC := consoleCore()

	combined := zapcore.NewTee(
		fileC,
		consoleC,
	)

	logger := zap.New(combined, zap.AddCaller(), zap.AddStacktrace(zap.InfoLevel))
	return logger, nil
}

func main() {
	cfg, err := config.NewConfig()

	if err != nil {
		log.Fatalf("can not get application config: %s", err)
		return
	}

	logger, err := NewLogger()
	if err != nil {
		log.Fatalf("can not create file logger: %s", err)
		return
	}

	log.Info("starting app")

	app.Run(logger, cfg)

	log.Info("service shut down")
}
