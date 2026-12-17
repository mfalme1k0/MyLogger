package com.mfalme1k0.logger.formatters;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class DefaultLogFormatterTest {

    private final DefaultLogFormatter formatter = new DefaultLogFormatter();

    @Test
    void shouldFormatAllLogEventFields() {
        LogEvent event = new LogEvent(
                Instant.parse("2026-12-17T10:00:00Z"),
                LogLevel.INFO,
                "com.example.Application",
                "Application started",
                null,
                "main"
        );

        String expected =
                "2026-12-17T10:00:00Z [INFO] [main] "
                + "com.example.Application - Application started";

        assertEquals(expected, formatter.format(event));
    }

    @Test
    void shouldAppendThrowableStackTraceWhenPresent() {
        Throwable throwable = new IllegalStateException("Something failed");

        LogEvent event = new LogEvent(
                Instant.parse("2026-12-17T10:00:00Z"),
                LogLevel.ERROR,
                "com.example.Application",
                "Application failed",
                throwable,
                "main"
        );

        String formatted = formatter.format(event);

        assertTrue(formatted.startsWith(
                "2026-12-17T10:00:00Z [ERROR] [main] "
                + "com.example.Application - Application failed"
        ));
        assertTrue(formatted.contains("java.lang.IllegalStateException: Something failed"));
        assertTrue(formatted.contains("at "));
    }

    @Test
    void shouldNotAppendStackTraceWhenThrowableIsAbsent() {
        LogEvent event = new LogEvent(
                Instant.parse("2026-12-17T10:00:00Z"),
                LogLevel.INFO,
                "com.example.Application",
                "Application started",
                null,
                "main"
        );

        String formatted = formatter.format(event);

        assertFalse(formatted.contains("Exception"));
        assertFalse(formatted.contains("at "));
    }

    @Test
    void shouldRejectNullEvent() {
        assertThrows(
                NullPointerException.class,
                () -> formatter.format(null)
        );
    }
}
