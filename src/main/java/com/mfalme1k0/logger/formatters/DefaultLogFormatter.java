package com.mfalme1k0.logger.formatters;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.spi.formatter.LogFormatter;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Objects;

public final class DefaultLogFormatter implements LogFormatter {

    @Override
    public String format(LogEvent event) {
        Objects.requireNonNull(event, "event");

        StringBuilder formatted = new StringBuilder()
                .append(event.timestamp())
                .append(" [")
                .append(event.level())
                .append("] [")
                .append(event.threadName())
                .append("] ")
                .append(event.loggerName())
                .append(" - ")
                .append(event.message());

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
}
