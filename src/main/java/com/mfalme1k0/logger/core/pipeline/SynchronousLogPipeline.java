package com.mfalme1k0.logger.core.pipeline;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.List;
import java.util.Objects;

public final class SynchronousLogPipeline {

    private final LogLevel threshold;
    private final List<LogHandler> handlers;

    public SynchronousLogPipeline(
            LogLevel threshold,
            List<LogHandler> handlers
    ) {
        this.threshold = Objects.requireNonNull(threshold, "threshold");
        this.handlers = List.copyOf(
                Objects.requireNonNull(handlers, "handlers")
        );
    }

    public void publish(LogEvent event) {
        Objects.requireNonNull(event, "event");

        if (!threshold.allows(event.level())) {
            return;
        }

        for (LogHandler handler : handlers) {
            handler.publish(event);
        }
    }
}
