
package com.mfalme1k0.logger.spi.formatter;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class LogFormatterContractTest {

    @Test
    void shouldFormatLogEvent() {
        LogFormatter formatter = new TestFormatter();
        LogEvent event = createEvent();

        assertEquals("INFO - Application started", formatter.format(event));
    }

    @Test
    void shouldRejectNullEvent() {
        LogFormatter formatter = new TestFormatter();

        assertThrows(
                NullPointerException.class,
                () -> formatter.format(null)
        );
    }

    private static LogEvent createEvent() {
        return new LogEvent(
                Instant.parse("2026-12-17T10:00:00Z"),
                LogLevel.INFO,
                "com.example.Application",
                "Application started",
                null,
                "main"
        );
    }

    private static final class TestFormatter implements LogFormatter {

        @Override
        public String format(LogEvent event) {
            java.util.Objects.requireNonNull(event, "event");
            return event.level() + " - " + event.message();
        }
    }
}
