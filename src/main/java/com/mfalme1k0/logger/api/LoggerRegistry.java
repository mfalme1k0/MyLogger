package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.pipeline.LogPipeline;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Named logger factory sharing a single {@link LogPipeline}. Loggers created
 * through this registry share handlers, threshold, and lifecycle with the
 * owning {@link LoggerContext}.
 */
public final class LoggerRegistry {

    private final LogPipeline pipeline;
    private final ConcurrentMap<String, Logger> loggers = new ConcurrentHashMap<>();

    LoggerRegistry(LogPipeline pipeline) {
        this.pipeline = Objects.requireNonNull(pipeline, "pipeline");
    }

    /**
     * Returns the logger for {@code name}, creating it on first use.
     */
    public Logger getLogger(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return loggers.computeIfAbsent(name, n -> new DefaultLogger(n, pipeline));
    }

    public int size() {
        return loggers.size();
    }
}
