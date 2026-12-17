package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.level.LogLevel;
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
        SynchronousLogPipeline pipeline =
                new SynchronousLogPipeline(threshold, handlers);

        return new DefaultLogger(name, pipeline);
    }
    public static LoggerContext createContext(
            String name,
            LogLevel threshold,
            List<LogHandler> handlers
    ) {
        SynchronousLogPipeline pipeline =
                new SynchronousLogPipeline(threshold, handlers);

        Logger logger = new DefaultLogger(name, pipeline);

        return new LoggerContext(logger, pipeline);
    }
}