package com.mfalme1k0.logger.slf4j;

import com.mfalme1k0.logger.api.LoggingSystem;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.message.MessageFormatter;
import org.slf4j.Logger;
import org.slf4j.Marker;
import org.slf4j.helpers.AbstractLogger;

/**
 * SLF4J {@link Logger} backed by MyLogger. Markers from SLF4J are recorded
 * via {@link com.mfalme1k0.logger.core.marker.Markers} for the duration of
 * the call when present.
 */
final class MyLoggerSlf4jLogger extends AbstractLogger {

    private final String name;

    MyLoggerSlf4jLogger(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    protected String getFullyQualifiedCallerName() {
        return MyLoggerSlf4jLogger.class.getName();
    }

    @Override
    protected void handleNormalizedLoggingCall(
            org.slf4j.event.Level level,
            Marker marker,
            String messagePattern,
            Object[] arguments,
            Throwable throwable
    ) {
        com.mfalme1k0.logger.api.Logger logger = LoggingSystem.getLogger(name);
        LogLevel myLevel = toMyLevel(level);

        if (!logger.isEnabled(myLevel)) {
            return;
        }

        boolean markerAdded = false;
        if (marker != null) {
            com.mfalme1k0.logger.core.marker.Markers.add(marker.getName());
            markerAdded = true;
        }
        try {
            String message = MessageFormatter.format(messagePattern, arguments);
            switch (myLevel) {
                case TRACE -> {
                    if (throwable != null) logger.trace(message, throwable);
                    else logger.trace(message);
                }
                case DEBUG -> {
                    if (throwable != null) logger.debug(message, throwable);
                    else logger.debug(message);
                }
                case INFO -> {
                    if (throwable != null) logger.info(message, throwable);
                    else logger.info(message);
                }
                case WARN -> {
                    if (throwable != null) logger.warn(message, throwable);
                    else logger.warn(message);
                }
                case ERROR -> {
                    if (throwable != null) logger.error(message, throwable);
                    else logger.error(message);
                }
                default -> {
                    // OFF should never arrive
                }
            }
        } finally {
            if (markerAdded && marker != null) {
                com.mfalme1k0.logger.core.marker.Markers.remove(marker.getName());
            }
        }
    }

    @Override
    public boolean isTraceEnabled() {
        return LoggingSystem.getLogger(name).isEnabled(LogLevel.TRACE);
    }

    @Override
    public boolean isTraceEnabled(Marker marker) {
        return isTraceEnabled();
    }

    @Override
    public boolean isDebugEnabled() {
        return LoggingSystem.getLogger(name).isEnabled(LogLevel.DEBUG);
    }

    @Override
    public boolean isDebugEnabled(Marker marker) {
        return isDebugEnabled();
    }

    @Override
    public boolean isInfoEnabled() {
        return LoggingSystem.getLogger(name).isEnabled(LogLevel.INFO);
    }

    @Override
    public boolean isInfoEnabled(Marker marker) {
        return isInfoEnabled();
    }

    @Override
    public boolean isWarnEnabled() {
        return LoggingSystem.getLogger(name).isEnabled(LogLevel.WARN);
    }

    @Override
    public boolean isWarnEnabled(Marker marker) {
        return isWarnEnabled();
    }

    @Override
    public boolean isErrorEnabled() {
        return LoggingSystem.getLogger(name).isEnabled(LogLevel.ERROR);
    }

    @Override
    public boolean isErrorEnabled(Marker marker) {
        return isErrorEnabled();
    }

    private static LogLevel toMyLevel(org.slf4j.event.Level level) {
        return switch (level) {
            case TRACE -> LogLevel.TRACE;
            case DEBUG -> LogLevel.DEBUG;
            case INFO -> LogLevel.INFO;
            case WARN -> LogLevel.WARN;
            case ERROR -> LogLevel.ERROR;
        };
    }
}
