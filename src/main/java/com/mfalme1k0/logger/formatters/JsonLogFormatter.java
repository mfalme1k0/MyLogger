package com.mfalme1k0.logger.formatters;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.spi.formatter.LogFormatter;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Emits one JSON object per event (JSON Lines style). Suitable for log
 * aggregators. No external JSON library is required.
 */
public final class JsonLogFormatter implements LogFormatter {

    @Override
    public String format(LogEvent event) {
        Objects.requireNonNull(event, "event");

        StringBuilder json = new StringBuilder(128);
        json.append('{');
        appendField(json, "timestamp", event.timestamp().toString(), true);
        appendField(json, "level", event.level().name(), false);
        appendField(json, "thread", event.threadName(), false);
        appendField(json, "logger", event.loggerName(), false);
        appendField(json, "message", event.message(), false);

        Set<String> markers = event.markers();
        if (markers != null && !markers.isEmpty()) {
            json.append(",\"markers\":[");
            boolean firstMarker = true;
            for (String marker : markers) {
                if (!firstMarker) {
                    json.append(',');
                }
                firstMarker = false;
                json.append('"').append(escapeJson(marker)).append('"');
            }
            json.append(']');
        }

        Map<String, String> context = event.context();
        if (context != null && !context.isEmpty()) {
            json.append(",\"context\":{");
            boolean first = true;
            for (Map.Entry<String, String> entry : context.entrySet()) {
                if (!first) {
                    json.append(',');
                }
                first = false;
                json.append('"').append(escapeJson(entry.getKey())).append('"')
                        .append(':')
                        .append('"').append(escapeJson(entry.getValue())).append('"');
            }
            json.append('}');
        }

        if (event.throwable() != null) {
            appendField(json, "exception", stackTrace(event.throwable()), false);
        }

        json.append('}');
        return json.toString();
    }

    private static void appendField(
            StringBuilder json,
            String name,
            String value,
            boolean first
    ) {
        if (!first) {
            json.append(',');
        }
        json.append('"').append(name).append('"').append(':')
                .append('"').append(escapeJson(value)).append('"');
    }

    private static String stackTrace(Throwable throwable) {
        StringWriter buffer = new StringWriter();
        try (PrintWriter writer = new PrintWriter(buffer)) {
            throwable.printStackTrace(writer);
        }
        return buffer.toString();
    }

    static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder escaped = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (c < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) c));
                    } else {
                        escaped.append(c);
                    }
                }
            }
        }
        return escaped.toString();
    }
}
