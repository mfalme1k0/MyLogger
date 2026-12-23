package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.level.LogLevel;

import java.util.function.Supplier;

/**
 * Consumer-facing logging API.
 *
 * <p>Parameterized overloads use SLF4J-style {@code {}} placeholders.
 * When both a pattern overload and a {@code (String, Throwable)} overload
 * could apply, the throwable overload is preferred by the compiler for a
 * single {@link Throwable} argument.
 */
public interface Logger {

    String name();

    boolean isEnabled(LogLevel level);

    void trace(String message);

    void trace(String message, Throwable throwable);

    void trace(String pattern, Object arg);

    void trace(String pattern, Object arg1, Object arg2);

    void trace(String pattern, Object... args);

    void debug(String message);

    void debug(String message, Throwable throwable);

    void debug(String pattern, Object arg);

    void debug(String pattern, Object arg1, Object arg2);

    void debug(String pattern, Object... args);

    void info(String message);

    void info(String message, Throwable throwable);

    void info(String pattern, Object arg);

    void info(String pattern, Object arg1, Object arg2);

    void info(String pattern, Object... args);

    void warn(String message);

    void warn(String message, Throwable throwable);

    void warn(String pattern, Object arg);

    void warn(String pattern, Object arg1, Object arg2);

    void warn(String pattern, Object... args);

    void error(String message);

    void error(String message, Throwable throwable);

    void error(String pattern, Object arg);

    void error(String pattern, Object arg1, Object arg2);

    void error(String pattern, Object... args);

    /**
     * Lazy message variants. The supplier is invoked only when the level is
     * enabled, avoiding expensive string work for filtered events.
     */
    void trace(Supplier<String> messageSupplier);

    void debug(Supplier<String> messageSupplier);

    void info(Supplier<String> messageSupplier);

    void warn(Supplier<String> messageSupplier);

    void error(Supplier<String> messageSupplier);
}

