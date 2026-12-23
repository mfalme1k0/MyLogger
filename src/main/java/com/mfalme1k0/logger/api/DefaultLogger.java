package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.context.MDC;
import com.mfalme1k0.logger.core.marker.Markers;
import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.message.MessageFormatter;
import com.mfalme1k0.logger.core.pipeline.LogPipeline;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.function.Supplier;

public final class DefaultLogger implements Logger {

    private final String name;
    private final LogPipeline pipeline;
    private final Clock clock;

    public DefaultLogger(String name, LogPipeline pipeline) {
        this(name, pipeline, Clock.systemUTC());
    }

    public DefaultLogger(String name, LogPipeline pipeline, Clock clock) {
        this.name = Objects.requireNonNull(name, "name");

        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }

        this.pipeline = Objects.requireNonNull(pipeline, "pipeline");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean isEnabled(LogLevel level) {
        return pipeline.isEnabled(level);
    }

    @Override
    public void trace(String message) {
        log(LogLevel.TRACE, message, null);
    }

    @Override
    public void trace(String message, Throwable throwable) {
        log(LogLevel.TRACE, message, throwable);
    }

    @Override
    public void trace(String pattern, Object arg) {
        logFormatted(LogLevel.TRACE, pattern, arg);
    }

    @Override
    public void trace(String pattern, Object arg1, Object arg2) {
        logFormatted(LogLevel.TRACE, pattern, arg1, arg2);
    }

    @Override
    public void trace(String pattern, Object... args) {
        logFormatted(LogLevel.TRACE, pattern, args);
    }

    @Override
    public void debug(String message) {
        log(LogLevel.DEBUG, message, null);
    }

    @Override
    public void debug(String message, Throwable throwable) {
        log(LogLevel.DEBUG, message, throwable);
    }

    @Override
    public void debug(String pattern, Object arg) {
        logFormatted(LogLevel.DEBUG, pattern, arg);
    }

    @Override
    public void debug(String pattern, Object arg1, Object arg2) {
        logFormatted(LogLevel.DEBUG, pattern, arg1, arg2);
    }

    @Override
    public void debug(String pattern, Object... args) {
        logFormatted(LogLevel.DEBUG, pattern, args);
    }

    @Override
    public void info(String message) {
        log(LogLevel.INFO, message, null);
    }

    @Override
    public void info(String message, Throwable throwable) {
        log(LogLevel.INFO, message, throwable);
    }

    @Override
    public void info(String pattern, Object arg) {
        logFormatted(LogLevel.INFO, pattern, arg);
    }

    @Override
    public void info(String pattern, Object arg1, Object arg2) {
        logFormatted(LogLevel.INFO, pattern, arg1, arg2);
    }

    @Override
    public void info(String pattern, Object... args) {
        logFormatted(LogLevel.INFO, pattern, args);
    }

    @Override
    public void warn(String message) {
        log(LogLevel.WARN, message, null);
    }

    @Override
    public void warn(String message, Throwable throwable) {
        log(LogLevel.WARN, message, throwable);
    }

    @Override
    public void warn(String pattern, Object arg) {
        logFormatted(LogLevel.WARN, pattern, arg);
    }

    @Override
    public void warn(String pattern, Object arg1, Object arg2) {
        logFormatted(LogLevel.WARN, pattern, arg1, arg2);
    }

    @Override
    public void warn(String pattern, Object... args) {
        logFormatted(LogLevel.WARN, pattern, args);
    }

    @Override
    public void error(String message) {
        log(LogLevel.ERROR, message, null);
    }

    @Override
    public void error(String message, Throwable throwable) {
        log(LogLevel.ERROR, message, throwable);
    }

    @Override
    public void error(String pattern, Object arg) {
        logFormatted(LogLevel.ERROR, pattern, arg);
    }

    @Override
    public void error(String pattern, Object arg1, Object arg2) {
        logFormatted(LogLevel.ERROR, pattern, arg1, arg2);
    }

    @Override
    public void error(String pattern, Object... args) {
        logFormatted(LogLevel.ERROR, pattern, args);
    }


    @Override
    public void trace(Supplier<String> messageSupplier) {
        logSupplier(LogLevel.TRACE, messageSupplier);
    }

    @Override
    public void debug(Supplier<String> messageSupplier) {
        logSupplier(LogLevel.DEBUG, messageSupplier);
    }

    @Override
    public void info(Supplier<String> messageSupplier) {
        logSupplier(LogLevel.INFO, messageSupplier);
    }

    @Override
    public void warn(Supplier<String> messageSupplier) {
        logSupplier(LogLevel.WARN, messageSupplier);
    }

    @Override
    public void error(Supplier<String> messageSupplier) {
        logSupplier(LogLevel.ERROR, messageSupplier);
    }

    private void logSupplier(LogLevel level, Supplier<String> messageSupplier) {
        if (!pipeline.isEnabled(level)) {
            return;
        }
        Objects.requireNonNull(messageSupplier, "messageSupplier");
        log(level, messageSupplier.get(), null);
    }

    private void logFormatted(LogLevel level, String pattern, Object... args) {
        if (!pipeline.isEnabled(level)) {
            return;
        }

        Throwable throwable = null;
        Object[] messageArgs = args;

        if (args != null && args.length > 0 && args[args.length - 1] instanceof Throwable last) {
            throwable = last;
            messageArgs = new Object[args.length - 1];
            System.arraycopy(args, 0, messageArgs, 0, args.length - 1);
        }

        log(level, MessageFormatter.format(pattern, messageArgs), throwable);
    }

    private void log(LogLevel level, String message, Throwable throwable) {
        if (!pipeline.isEnabled(level)) {
            return;
        }

        String safeMessage = message == null ? "null" : message;

        LogEvent event = new LogEvent(
                clock.instant(),
                level,
                name,
                safeMessage,
                throwable,
                Thread.currentThread().getName(),
                MDC.getCopyOfContextMap(),
                Markers.getCopy()
        );

        pipeline.publish(event);
    }
}
