package com.mfalme1k0.logger.core.pipeline;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

public final class SynchronousLogPipeline {

    private final LogLevel threshold;
    private final CopyOnWriteArrayList<LogHandler> handlers;

    public SynchronousLogPipeline(
            LogLevel threshold,
            List<LogHandler> handlers
    ) {
        this.threshold = Objects.requireNonNull(threshold, "threshold");
        this.handlers = new CopyOnWriteArrayList<>(
                Objects.requireNonNull(handlers, "handlers")
        );

        if (this.handlers.contains(null)) {
            throw new NullPointerException("handlers must not contain null");
        }
    }

    public synchronized void addHandler(LogHandler handler) {
        Objects.requireNonNull(handler, "handler");

        for (LogHandler existing : handlers) {
            if (existing == handler) {
                throw new IllegalArgumentException(
                        "Handler is already registered"
                );
            }
        }

        handlers.add(handler);
    }

    public synchronized boolean removeHandler(LogHandler handler) {
        Objects.requireNonNull(handler, "handler");

        for (int i = 0; i < handlers.size(); i++) {
            if (handlers.get(i) == handler) {
                handlers.remove(i);
                return true;
            }
        }

        return false;
    }

    public void publish(LogEvent event) {
        Objects.requireNonNull(event, "event");

        if (!threshold.allows(event.level())) {
            return;
        }

        for (LogHandler handler : handlers) {
            try {
                handler.publish(event);
            } catch (RuntimeException ex) {
                System.err.println(
                        "[MyLogger] handler " + handler.getClass().getName()
                                + " failed to publish event at level " + event.level()
                                + ": " + ex);
            }
        }
    }
    public boolean isEnabled(LogLevel level) {
        return threshold.allows(level);
    }
}