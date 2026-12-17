package com.mfalme1k0.logger.core.event;

import com.mfalme1k0.logger.core.level.LogLevel;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable representation of a logging event.
 *
 * @param timestamp  when the event occurred
 * @param level      event severity
 * @param loggerName name of the logger that produced the event
 * @param message    event message
 * @param throwable  optional associated exception
 * @param threadName name of the thread that produced the event
 */
public record LogEvent(
        Instant timestamp,
        LogLevel level,
        String loggerName,
        String message,
        Throwable throwable,
        String threadName
) {

    public LogEvent {
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(loggerName, "loggerName");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(threadName, "threadName");

        if (level == LogLevel.OFF) {
            throw new IllegalArgumentException(
                    "OFF is a threshold, not an event level"
            );
        }

        if (loggerName.isBlank()) {
            throw new IllegalArgumentException("loggerName must not be blank");
        }

        if (threadName.isBlank()) {
            throw new IllegalArgumentException("threadName must not be blank");
        }
    }
}