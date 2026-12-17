
package com.mfalme1k0.logger.core.event;

import com.mfalme1k0.logger.core.level.LogLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class LogEventTest {

    private static final Instant TIMESTAMP =
            Instant.parse("2026-12-17T10:00:00Z");

    private static final String LOGGER_NAME = "com.example.Application";
    private static final String MESSAGE = "Application started";
    private static final String THREAD_NAME = "main";

    private LogEvent createEvent() {
        return new LogEvent(
                TIMESTAMP,
                LogLevel.INFO,
                LOGGER_NAME,
                MESSAGE,
                null,
                THREAD_NAME
        );
    }

    @Test
    void shouldExposeAllSuppliedEventProperties() {
        LogEvent event = createEvent();

        assertEquals(TIMESTAMP, event.timestamp());
        assertEquals(LogLevel.INFO, event.level());
        assertEquals(LOGGER_NAME, event.loggerName());
        assertEquals(MESSAGE, event.message());
        assertNull(event.throwable());
        assertEquals(THREAD_NAME, event.threadName());
    }

    @Test
    void shouldPreserveOptionalThrowable() {
        RuntimeException exception =
                new RuntimeException("Something failed");

        LogEvent event = new LogEvent(
                TIMESTAMP,
                LogLevel.ERROR,
                LOGGER_NAME,
                MESSAGE,
                exception,
                THREAD_NAME
        );

        assertSame(exception, event.throwable());
    }

    @Test
    void shouldRejectNullTimestamp() {
        assertThrows(NullPointerException.class, () ->
                new LogEvent(null, LogLevel.INFO, LOGGER_NAME,
                        MESSAGE, null, THREAD_NAME));
    }

    @Test
    void shouldRejectNullLevel() {
        assertThrows(NullPointerException.class, () ->
                new LogEvent(TIMESTAMP, null, LOGGER_NAME,
                        MESSAGE, null, THREAD_NAME));
    }

    @Test
    void shouldRejectOffAsAnEventLevel() {
        assertThrows(IllegalArgumentException.class, () ->
                new LogEvent(TIMESTAMP, LogLevel.OFF, LOGGER_NAME,
                        MESSAGE, null, THREAD_NAME));
    }

    @Test
    void shouldRejectNullLoggerName() {
        assertThrows(NullPointerException.class, () ->
                new LogEvent(TIMESTAMP, LogLevel.INFO, null,
                        MESSAGE, null, THREAD_NAME));
    }

    @Test
    void shouldRejectBlankLoggerName() {
        assertThrows(IllegalArgumentException.class, () ->
                new LogEvent(TIMESTAMP, LogLevel.INFO, "  ",
                        MESSAGE, null, THREAD_NAME));
    }

    @Test
    void shouldRejectNullMessage() {
        assertThrows(NullPointerException.class, () ->
                new LogEvent(TIMESTAMP, LogLevel.INFO, LOGGER_NAME,
                        null, null, THREAD_NAME));
    }

    @Test
    void shouldRejectNullThreadName() {
        assertThrows(NullPointerException.class, () ->
                new LogEvent(TIMESTAMP, LogLevel.INFO, LOGGER_NAME,
                        MESSAGE, null, null));
    }

    @Test
    void shouldRejectBlankThreadName() {
        assertThrows(IllegalArgumentException.class, () ->
                new LogEvent(TIMESTAMP, LogLevel.INFO, LOGGER_NAME,
                        MESSAGE, null, "  "));
    }

    @Test
    void shouldHaveValueBasedEquality() {
        LogEvent first = createEvent();
        LogEvent second = createEvent();

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}
