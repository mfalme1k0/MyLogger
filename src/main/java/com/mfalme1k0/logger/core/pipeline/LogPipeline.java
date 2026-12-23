package com.mfalme1k0.logger.core.pipeline;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;

/**
 * Internal contract shared by synchronous and asynchronous pipelines.
 */
public interface LogPipeline {

    void publish(LogEvent event);

    boolean isEnabled(LogLevel level);

    /**
     * Returns the current severity threshold. After {@link #close()}, may
     * still report the last configured threshold even though
     * {@link #isEnabled} returns false for every level.
     */
    LogLevel getThreshold();

    /**
     * Replaces the severity threshold at runtime. Rejected after
     * {@link #close()}.
     */
    void setThreshold(LogLevel threshold);

    void addHandler(LogHandler handler);

    boolean removeHandler(LogHandler handler);

    void flush();

    void close();

    boolean isClosed();
}
