package com.mfalme1k0.logger.formatters;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonLogFormatterTest {

    private final JsonLogFormatter formatter = new JsonLogFormatter();

    @Test
    void formatsCoreFieldsAsJsonObject() {
        LogEvent event = new LogEvent(
                Instant.parse("2026-12-23T10:00:00Z"),
                LogLevel.INFO,
                "app",
                "hello",
                null,
                "main"
        );

        String json = formatter.format(event);
        assertTrue(json.startsWith("{") && json.endsWith("}"));
        assertTrue(json.contains("\"timestamp\":\"2026-12-23T10:00:00Z\""));
        assertTrue(json.contains("\"level\":\"INFO\""));
        assertTrue(json.contains("\"logger\":\"app\""));
        assertTrue(json.contains("\"message\":\"hello\""));
        assertTrue(json.contains("\"thread\":\"main\""));
    }

    @Test
    void escapesQuotesAndControlCharacters() {
        LogEvent event = new LogEvent(
                Instant.parse("2026-12-23T10:00:00Z"),
                LogLevel.WARN,
                "app",
                "say \"hi\"\nnext",
                null,
                "main"
        );

        String json = formatter.format(event);
        assertTrue(json.contains("say \\\"hi\\\"\\nnext"), json);
    }

    @Test
    void includesContextAndException() {
        LogEvent event = new LogEvent(
                Instant.parse("2026-12-23T10:00:00Z"),
                LogLevel.ERROR,
                "app",
                "failed",
                new IllegalStateException("boom"),
                "main",
                Map.of("requestId", "abc")
        );

        String json = formatter.format(event);
        assertTrue(json.contains("\"context\":{"));
        assertTrue(json.contains("\"requestId\":\"abc\""));
        assertTrue(json.contains("\"exception\":"));
        assertTrue(json.contains("IllegalStateException"));
    }
}
