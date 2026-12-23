package com.mfalme1k0.logger.handlers.file;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class RollingFileLogHandlerTest {

    @TempDir
    Path dir;

    @Test
    void rollsWhenSizeExceeded() throws Exception {
        Path log = dir.resolve("app.log");
        // Small limit so a few short lines force a roll.
        try (RollingFileLogHandler handler =
                     new RollingFileLogHandler(log, e -> e.message(), 40)) {
            for (int i = 0; i < 10; i++) {
                handler.publish(event("message-" + i));
            }
        }

        assertTrue(Files.exists(log));
        assertTrue(Files.exists(dir.resolve("app.1.log")),
                "expected at least one archive");

        long totalLines = 0;
        try (Stream<Path> paths = Files.list(dir)) {
            List<Path> files = paths.filter(p -> p.getFileName().toString().startsWith("app"))
                    .toList();
            assertTrue(files.size() >= 2, files.toString());
            for (Path file : files) {
                totalLines += Files.readAllLines(file, StandardCharsets.UTF_8).size();
            }
        }
        assertEquals(10, totalLines);
    }

    @Test
    void rejectsInvalidMaxBytes() {
        assertThrows(IllegalArgumentException.class, () ->
                new RollingFileLogHandler(dir.resolve("x.log"), e -> "x", 0));
    }

    private static LogEvent event(String message) {
        return new LogEvent(
                Instant.now(), LogLevel.INFO, "logger", message, null, "main");
    }
}
