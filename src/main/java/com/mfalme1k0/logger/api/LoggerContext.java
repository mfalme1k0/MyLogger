package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.pipeline.LogPipeline;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

public final class LoggerContext implements AutoCloseable {

    private final Logger logger;
    private final LogPipeline pipeline;
    private final LoggerRegistry registry;
    private final AtomicBoolean hookRegistered = new AtomicBoolean(false);

    LoggerContext(Logger logger, LogPipeline pipeline) {
        this.logger = Objects.requireNonNull(logger, "logger");
        this.pipeline = Objects.requireNonNull(pipeline, "pipeline");
        this.registry = new LoggerRegistry(pipeline);
    }

    public Logger logger() {
        return logger;
    }

    /**
     * Registry of named loggers that share this context's pipeline and
     * lifecycle. The primary logger from {@link #logger()} is independent
     * of names obtained here.
     */
    public LoggerRegistry registry() {
        return registry;
    }

    /**
     * Convenience for {@code registry().getLogger(name)}.
     */
    public Logger getLogger(String name) {
        return registry.getLogger(name);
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
     * Registers a JVM shutdown hook that flushes and closes this context.
     * Idempotent. Prefer try-with-resources in application code when possible.
     */
    public void registerShutdownHook() {
        if (!hookRegistered.compareAndSet(false, true)) {
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                flush();
            } catch (RuntimeException ignored) {
                // best effort during shutdown
            }
            try {
                close();
            } catch (RuntimeException ignored) {
                // best effort during shutdown
            }
        }, "mylogger-shutdown-" + logger.name()));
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
