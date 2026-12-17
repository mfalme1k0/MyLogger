package com.mfalme1k0.logger.handlers.console;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.formatter.LogFormatter;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ConsoleLogHandlerTest {

    @Test
    void shouldPublishFormattedEventToSuppliedStream() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream stream = new PrintStream(output, true, StandardCharsets.UTF_8);

        LogFormatter formatter = event -> event.level() + " - " + event.message();
        ConsoleLogHandler handler = new ConsoleLogHandler(formatter, stream);

        handler.publish(createEvent());

        assertEquals(
                "INFO - Application started" + System.lineSeparator(),
                output.toString(StandardCharsets.UTF_8)
        );
    }

    @Test
    void shouldFlushSuppliedStream() {
        TrackingPrintStream stream = new TrackingPrintStream();
        ConsoleLogHandler handler = new ConsoleLogHandler(
                event -> event.message(),
                stream
        );

        handler.flush();

        assertTrue(stream.flushed);
    }

    @Test
    void shouldNotCloseSuppliedStreamWhenHandlerIsClosed() {
        TrackingPrintStream stream = new TrackingPrintStream();
        ConsoleLogHandler handler = new ConsoleLogHandler(
                event -> event.message(),
                stream
        );

        handler.close();

        assertFalse(stream.closed);
        assertTrue(stream.flushed);
    }

    @Test
    void shouldRejectNullFormatter() {
        assertThrows(
                NullPointerException.class,
                () -> new ConsoleLogHandler(null, new PrintStream(new ByteArrayOutputStream()))
        );
    }

    @Test
    void shouldRejectNullStream() {
        assertThrows(
                NullPointerException.class,
                () -> new ConsoleLogHandler(event -> event.message(), null)
        );
    }

    @Test
    void shouldRejectNullEvent() {
        ConsoleLogHandler handler = new ConsoleLogHandler(
                event -> event.message(),
                new PrintStream(new ByteArrayOutputStream())
        );

        assertThrows(NullPointerException.class, () -> handler.publish(null));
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

    private static final class TrackingPrintStream extends PrintStream {

        private boolean flushed;
        private boolean closed;

        private TrackingPrintStream() {
            super(new ByteArrayOutputStream());
        }

        @Override
        public void flush() {
            flushed = true;
            super.flush();
        }

        @Override
        public void close() {
            closed = true;
            super.close();
        }
    }
}
