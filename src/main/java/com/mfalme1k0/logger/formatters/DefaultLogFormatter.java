package com.mfalme1k0.logger.formatters;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.spi.formatter.LogFormatter;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Default single-line text formatter. Newlines and carriage returns in the
 * logger name and message are escaped so untrusted input cannot forge
 * additional log entries. Non-empty MDC context is appended as key=value pairs.
 */
public final class DefaultLogFormatter implements LogFormatter {

    @Override
    public String format(LogEvent event) {
        Objects.requireNonNull(event, "event");

        StringBuilder formatted = new StringBuilder()
                .append(event.timestamp())
                .append(" [")
                .append(event.level())
                .append("] [")
                .append(escape(event.threadName()))
                .append("] ")
                .append(escape(event.loggerName()))
                .append(" - ")
                .append(escape(event.message()));

        Set<String> markers = event.markers();
        if (markers != null && !markers.isEmpty()) {
            formatted.append(" markers=");
            formatted.append(markers);
        }

        Map<String, String> context = event.context();
        if (context != null && !context.isEmpty()) {
            formatted.append(" {");
            boolean first = true;
            for (Map.Entry<String, String> entry : context.entrySet()) {
                if (!first) {
                    formatted.append(", ");
                }
                first = false;
                formatted.append(escape(entry.getKey()))
                        .append('=')
                        .append(escape(entry.getValue()));
            }
            formatted.append('}');
        }

        if (event.throwable() != null) {
            StringWriter stackTrace = new StringWriter();

            try (PrintWriter writer = new PrintWriter(stackTrace)) {
                event.throwable().printStackTrace(writer);
            }

            formatted.append(System.lineSeparator())
                    .append(stackTrace);
        }

        return formatted.toString();
    }

    /**
     * Escapes CR and LF so a single event remains a single logical line in
     * the primary log record (stack traces are appended separately).
     */
    static String escape(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        if (value.indexOf('\n') < 0 && value.indexOf('\r') < 0 && value.indexOf('\\') < 0) {
            return value;
        }
        return value
                .replace("\\", "\\\\")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }
}
