package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.pipeline.SynchronousLogPipeline;

import java.time.Instant;
import java.util.Objects;

public final class DefaultLogger implements Logger {

    private final String name;
    private final SynchronousLogPipeline pipeline;

    public DefaultLogger(String name, SynchronousLogPipeline pipeline) {
        this.name = Objects.requireNonNull(name, "name");

        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }

        this.pipeline = Objects.requireNonNull(pipeline, "pipeline");
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean isEnabled(LogLevel level) {
        return pipeline.isEnabled(level);
    }

    @Override
    public void trace(String message) {
        log(LogLevel.TRACE, message, null);
    }

    @Override
    public void trace(String message, Throwable throwable) {
        log(LogLevel.TRACE, message, throwable);
    }

    @Override
    public void debug(String message) {
        log(LogLevel.DEBUG, message, null);
    }

    @Override
    public void debug(String message, Throwable throwable) {
        log(LogLevel.DEBUG, message, throwable);
    }

    @Override
    public void info(String message) {
        log(LogLevel.INFO, message, null);
    }

    @Override
    public void info(String message, Throwable throwable) {
        log(LogLevel.INFO, message, throwable);
    }

    @Override
    public void warn(String message) {
        log(LogLevel.WARN, message, null);
    }

    @Override
    public void warn(String message, Throwable throwable) {
        log(LogLevel.WARN, message, throwable);
    }

    @Override
    public void error(String message) {
        log(LogLevel.ERROR, message, null);
    }

    @Override
    public void error(String message, Throwable throwable) {
        log(LogLevel.ERROR, message, throwable);
    }

    private void log(LogLevel level, String message, Throwable throwable) {
        if (!pipeline.isEnabled(level)) {
            return;
        }

        LogEvent event = new LogEvent(
                Instant.now(),
                level,
                name,
                message,
                throwable,
                Thread.currentThread().getName()
        );

        pipeline.publish(event);
    }
}