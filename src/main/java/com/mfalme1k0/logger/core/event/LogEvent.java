package com.mfalme1k0.logger.core.event;

import com.mfalme1k0.logger.core.level.LogLevel;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable representation of a logging event.
 *
 * @param timestamp  when the event occurred
 * @param level      event severity
 * @param loggerName name of the logger that produced the event
 * @param message    event message (already formatted when parameterized)
 * @param throwable  optional associated exception
 * @param threadName name of the thread that produced the event
 * @param context    immutable snapshot of MDC at publication time
 * @param markers    immutable snapshot of markers at publication time
 */
public record LogEvent(
        Instant timestamp,
        LogLevel level,
        String loggerName,
        String message,
        Throwable throwable,
        String threadName,
        Map<String, String> context,
        Set<String> markers
) {

    public LogEvent {
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(loggerName, "loggerName");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(threadName, "threadName");
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(markers, "markers");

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

        context = context.isEmpty() ? Map.of() : Map.copyOf(context);
        markers = markers.isEmpty() ? Set.of() : Set.copyOf(markers);
    }

    public LogEvent(
            Instant timestamp,
            LogLevel level,
            String loggerName,
            String message,
            Throwable throwable,
            String threadName
    ) {
        this(timestamp, level, loggerName, message, throwable, threadName, Map.of(), Set.of());
    }

    public LogEvent(
            Instant timestamp,
            LogLevel level,
            String loggerName,
            String message,
            Throwable throwable,
            String threadName,
            Map<String, String> context
    ) {
        this(timestamp, level, loggerName, message, throwable, threadName, context, Set.of());
    }
}
