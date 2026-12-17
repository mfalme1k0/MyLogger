package com.mfalme1k0.logger.handlers.console;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.spi.formatter.LogFormatter;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.io.PrintStream;
import java.util.Objects;

public final class ConsoleLogHandler implements LogHandler {

    private final LogFormatter formatter;
    private final PrintStream stream;

    public ConsoleLogHandler(LogFormatter formatter, PrintStream stream) {
        this.formatter = Objects.requireNonNull(formatter, "formatter");
        this.stream = Objects.requireNonNull(stream, "stream");
    }

    @Override
    public void publish(LogEvent event) {
        Objects.requireNonNull(event, "event");
        stream.println(formatter.format(event));
    }

    @Override
    public void flush() {
        stream.flush();
    }

    @Override
    public void close() {
        flush();
    }
}
