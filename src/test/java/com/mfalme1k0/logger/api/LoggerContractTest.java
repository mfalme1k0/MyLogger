package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.level.LogLevel;

import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoggerContractTest {

    @Test
    void shouldExposeLoggerName() {
        Logger logger = new TestLogger("com.example.Application");

        assertEquals("com.example.Application", logger.name());
    }

    @Test
    void shouldExposeAllSupportedLogLevels() {
        Logger logger = new TestLogger("com.example.Application");

        assertDoesNotThrow(() -> {
            logger.trace("trace");
            logger.debug("debug");
            logger.info("info");
            logger.warn("warn");
            logger.error("error");
        });
    }

    @Test
    void shouldAcceptThrowableForEveryLogLevel() {
        Logger logger = new TestLogger("com.example.Application");
        RuntimeException exception = new RuntimeException("failure");

        assertDoesNotThrow(() -> {
            logger.trace("trace", exception);
            logger.debug("debug", exception);
            logger.info("info", exception);
            logger.warn("warn", exception);
            logger.error("error", exception);
        });
    }

    @Test
    void shouldExposeIsEnabledForEveryLogLevel() {
        Logger logger = new TestLogger("com.example.Application");

        assertDoesNotThrow(() -> {
            logger.isEnabled(LogLevel.TRACE);
            logger.isEnabled(LogLevel.DEBUG);
            logger.isEnabled(LogLevel.INFO);
            logger.isEnabled(LogLevel.WARN);
            logger.isEnabled(LogLevel.ERROR);
        });
    }

    private static final class TestLogger implements Logger {

        private final String name;

        private TestLogger(String name) {
            this.name = name;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public boolean isEnabled(LogLevel level) {
            return true;
        }

        @Override public void trace(String message) {}
        @Override public void trace(String message, Throwable throwable) {}
        @Override public void trace(String pattern, Object arg) {}
        @Override public void trace(String pattern, Object arg1, Object arg2) {}
        @Override public void trace(String pattern, Object... args) {}

        @Override public void debug(String message) {}
        @Override public void debug(String message, Throwable throwable) {}
        @Override public void debug(String pattern, Object arg) {}
        @Override public void debug(String pattern, Object arg1, Object arg2) {}
        @Override public void debug(String pattern, Object... args) {}

        @Override public void info(String message) {}
        @Override public void info(String message, Throwable throwable) {}
        @Override public void info(String pattern, Object arg) {}
        @Override public void info(String pattern, Object arg1, Object arg2) {}
        @Override public void info(String pattern, Object... args) {}

        @Override public void warn(String message) {}
        @Override public void warn(String message, Throwable throwable) {}
        @Override public void warn(String pattern, Object arg) {}
        @Override public void warn(String pattern, Object arg1, Object arg2) {}
        @Override public void warn(String pattern, Object... args) {}

        @Override public void error(String message) {}
        @Override public void error(String message, Throwable throwable) {}
        @Override public void error(String pattern, Object arg) {}
        @Override public void error(String pattern, Object arg1, Object arg2) {}
        @Override public void error(String pattern, Object... args) {}

        @Override public void trace(Supplier<String> messageSupplier) {}
        @Override public void debug(Supplier<String> messageSupplier) {}
        @Override public void info(Supplier<String> messageSupplier) {}
        @Override public void warn(Supplier<String> messageSupplier) {}
        @Override public void error(Supplier<String> messageSupplier) {}
    }
}

