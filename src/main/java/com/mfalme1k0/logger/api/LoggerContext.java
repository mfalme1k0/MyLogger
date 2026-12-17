package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.pipeline.SynchronousLogPipeline;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.Objects;

public final class LoggerContext {

    private final Logger logger;
    private final SynchronousLogPipeline pipeline;

    LoggerContext(Logger logger, SynchronousLogPipeline pipeline) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.pipeline = Objects.requireNonNull(pipeline, "pipeline");
    }

    public Logger logger() {
        return logger;
    }

    public void addHandler(LogHandler handler) {
        pipeline.addHandler(handler);
    }

    public boolean removeHandler(LogHandler handler) {
        return pipeline.removeHandler(handler);
    }
}