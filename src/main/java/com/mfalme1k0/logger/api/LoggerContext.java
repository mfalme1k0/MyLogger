package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.pipeline.LogPipeline;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.Objects;

public final class LoggerContext implements AutoCloseable {

    private final Logger logger;
    private final LogPipeline pipeline;

    LoggerContext(Logger logger, LogPipeline pipeline) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.pipeline = Objects.requireNonNull(pipeline, "pipeline");
    }

    public Logger logger() {
        return logger;
    }

    public LogLevel getThreshold() {
        return pipeline.getThreshold();
    }

    /**
     * Changes the severity threshold for subsequent events. Has no effect
     * on events already queued on an asynchronous pipeline.
     */
    public void setThreshold(LogLevel threshold) {
        pipeline.setThreshold(threshold);
    }

    public void addHandler(LogHandler handler) {
        pipeline.addHandler(handler);
    }

    public boolean removeHandler(LogHandler handler) {
        return pipeline.removeHandler(handler);
    }

    /** Flushes every registered handler. Has no effect after {@link #close()}. */
    public void flush() {
        pipeline.flush();
    }

    /**
     * Closes every handler currently registered with this context and stops
     * logging. Handlers removed earlier are not closed. Safe to call more
     * than once.
     */
    @Override
    public void close() {
        pipeline.close();
    }
}
