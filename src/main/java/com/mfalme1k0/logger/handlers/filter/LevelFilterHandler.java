package com.mfalme1k0.logger.handlers.filter;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.Objects;

/**
 * Forwards events to a delegate only when the event level meets a minimum
 * threshold. Useful when the console should stay quiet while a file captures
 * DEBUG detail (or the reverse).
 */
public final class LevelFilterHandler implements LogHandler {

    private final LogHandler delegate;
    private final LogLevel minimum;

    public LevelFilterHandler(LogHandler delegate, LogLevel minimum) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.minimum = Objects.requireNonNull(minimum, "minimum");
    }

    @Override
    public void publish(LogEvent event) {
        Objects.requireNonNull(event, "event");
        if (minimum.allows(event.level())) {
            delegate.publish(event);
        }
    }

    @Override
    public void flush() {
        delegate.flush();
    }

    @Override
    public void close() {
        delegate.close();
    }

    public LogHandler delegate() {
        return delegate;
    }

    public LogLevel minimum() {
        return minimum;
    }
}
