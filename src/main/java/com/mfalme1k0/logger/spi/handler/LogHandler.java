package com.mfalme1k0.logger.spi.handler;

import com.mfalme1k0.logger.core.event.LogEvent;

public interface LogHandler extends AutoCloseable {

    void publish(LogEvent event);

    default void flush() {
    }

    @Override
    default void close() {
        flush();
    }
}