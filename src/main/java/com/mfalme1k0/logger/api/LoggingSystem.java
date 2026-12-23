package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.formatters.DefaultLogFormatter;
import com.mfalme1k0.logger.handlers.console.ConsoleLogHandler;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Process-wide logging bootstrap used by named registries and optional
 * integration bridges (e.g. SLF4J). Applications should call
 * {@link #initialize(LoggerContext)} once during startup. If left
 * uninitialized, a default console context at INFO is created on first use.
 */
public final class LoggingSystem {

    private static final AtomicReference<LoggerContext> CONTEXT = new AtomicReference<>();

    private LoggingSystem() {
    }

    public static void initialize(LoggerContext context) {
        Objects.requireNonNull(context, "context");
        CONTEXT.set(context);
    }

    public static LoggerContext context() {
        LoggerContext existing = CONTEXT.get();
        if (existing != null) {
            return existing;
        }
        synchronized (LoggingSystem.class) {
            existing = CONTEXT.get();
            if (existing != null) {
                return existing;
            }
            LogHandler console = new ConsoleLogHandler(
                    new DefaultLogFormatter(), System.out);
            LoggerContext created = LoggerFactory.createContext(
                    "root", LogLevel.INFO, List.of(console));
            CONTEXT.set(created);
            return created;
        }
    }

    public static Logger getLogger(String name) {
        return context().getLogger(name);
    }

    /**
     * Clears the process-wide context reference without closing it. Intended
     * for tests. Prefer {@link LoggerContext#close()} for real shutdown.
     */
    public static void reset() {
        CONTEXT.set(null);
    }
}
