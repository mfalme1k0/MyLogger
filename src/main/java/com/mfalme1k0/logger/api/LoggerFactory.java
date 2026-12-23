package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.pipeline.AsyncLogPipeline;
import com.mfalme1k0.logger.core.pipeline.LogPipeline;
import com.mfalme1k0.logger.core.pipeline.OverflowPolicy;
import com.mfalme1k0.logger.core.pipeline.SynchronousLogPipeline;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.List;

public final class LoggerFactory {

    private LoggerFactory() {
    }

    public static Logger create(
            String name,
            LogLevel threshold,
            List<LogHandler> handlers
    ) {
        LogPipeline pipeline = new SynchronousLogPipeline(threshold, handlers);
        return new DefaultLogger(name, pipeline);
    }

    public static LoggerContext createContext(
            String name,
            LogLevel threshold,
            List<LogHandler> handlers
    ) {
        LogPipeline pipeline = new SynchronousLogPipeline(threshold, handlers);
        Logger logger = new DefaultLogger(name, pipeline);
        return new LoggerContext(logger, pipeline);
    }

    /**
     * Creates an asynchronous logger with a bounded queue of 1024 events
     * and {@link OverflowPolicy#BLOCK} saturation behaviour.
     */
    public static Logger createAsync(
            String name,
            LogLevel threshold,
            List<LogHandler> handlers
    ) {
        LogPipeline pipeline = new AsyncLogPipeline(threshold, handlers);
        return new DefaultLogger(name, pipeline);
    }

    /**
     * Creates an asynchronous logging context with explicit queue capacity
     * and overflow policy.
     */
    public static LoggerContext createAsyncContext(
            String name,
            LogLevel threshold,
            List<LogHandler> handlers,
            int queueCapacity,
            OverflowPolicy overflowPolicy
    ) {
        LogPipeline pipeline = new AsyncLogPipeline(
                threshold, handlers, queueCapacity, overflowPolicy);
        Logger logger = new DefaultLogger(name, pipeline);
        return new LoggerContext(logger, pipeline);
    }

    /**
     * Creates an asynchronous logging context with defaults
     * (capacity 1024, {@link OverflowPolicy#BLOCK}).
     */
    public static LoggerContext createAsyncContext(
            String name,
            LogLevel threshold,
            List<LogHandler> handlers
    ) {
        return createAsyncContext(
                name, threshold, handlers, 1024, OverflowPolicy.BLOCK);
    }
}
