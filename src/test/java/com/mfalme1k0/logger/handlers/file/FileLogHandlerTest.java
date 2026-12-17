package com.mfalme1k0.logger.handlers.file;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class FileLogHandlerTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldWriteFormattedEventToFile() throws IOException {
        Path logFile = tempDir.resolve("application.log");

        try (FileLogHandler handler = new FileLogHandler(
                logFile,
                event -> event.level() + " - " + event.message()
        )) {
            handler.publish(createEvent());
        }

        assertEquals(
                "INFO - Application started" + System.lineSeparator(),
                Files.readString(logFile, StandardCharsets.UTF_8)
        );
    }

    @Test
    void shouldAppendToExistingFile() throws IOException {
        Path logFile = tempDir.resolve("application.log");
        Files.writeString(logFile, "Existing entry" + System.lineSeparator());

        try (FileLogHandler handler = new FileLogHandler(
                logFile,
                event -> event.message()
        )) {
            handler.publish(createEvent());
        }

        assertEquals(
                "Existing entry" + System.lineSeparator()
                        + "Application started" + System.lineSeparator(),
                Files.readString(logFile, StandardCharsets.UTF_8)
        );
    }

    @Test
    void shouldCreateMissingParentDirectories() throws IOException {
        Path logFile = tempDir.resolve("logs/application/application.log");

        try (FileLogHandler handler = new FileLogHandler(
                logFile,
                event -> event.message()
        )) {
            handler.publish(createEvent());
        }

        assertTrue(Files.exists(logFile));
    }

    @Test
    void shouldRejectNullPath() {
        assertThrows(
                NullPointerException.class,
                () -> new FileLogHandler(null, event -> event.message())
        );
    }

    @Test
    void shouldRejectNullFormatter() {
        assertThrows(
                NullPointerException.class,
                () -> new FileLogHandler(tempDir.resolve("application.log"), null)
        );
    }

    @Test
    void shouldRejectNullEvent() throws IOException {
        try (FileLogHandler handler = new FileLogHandler(
                tempDir.resolve("application.log"),
                event -> event.message()
        )) {
            assertThrows(
                    NullPointerException.class,
                    () -> handler.publish(null)
            );
        }
    }

    @Test
    void shouldRejectPublishingAfterClose() throws IOException {
        FileLogHandler handler = new FileLogHandler(
                tempDir.resolve("application.log"),
                event -> event.message()
        );

        handler.close();

        assertThrows(
                IllegalStateException.class,
                () -> handler.publish(createEvent())
        );
    }

    @Test
    void shouldAllowRepeatedClose() throws IOException {
        FileLogHandler handler = new FileLogHandler(
                tempDir.resolve("application.log"),
                event -> event.message()
        );

        assertDoesNotThrow(() -> {
            handler.close();
            handler.close();
        });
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
    @Test
    void shouldFlushPendingEntriesWhenClosed() throws IOException {
        Path logFile = tempDir.resolve("application.log");

        FileLogHandler handler = new FileLogHandler(
                logFile,
                event -> event.message()
        );

        handler.publish(createEvent());

        handler.close();

        assertEquals(
                "Application started" + System.lineSeparator(),
                Files.readString(logFile, StandardCharsets.UTF_8)
        );
    }
    @Test
    void shouldRejectFlushAfterClose() throws IOException {
        FileLogHandler handler = new FileLogHandler(
                tempDir.resolve("application.log"),
                event -> event.message()
        );

        handler.close();

        assertThrows(
                IllegalStateException.class,
                handler::flush
        );
    }
}
