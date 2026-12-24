package com.mfalme1k0.logger.handlers.file;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.spi.formatter.LogFormatter;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/**
 * Appends formatted log events to a file. Creates missing parent directories.
 * Each published event is flushed so a process crash does not lose recent
 * entries. The handler owns its writer and closes it on {@link #close()}.
 */
public final class FileLogHandler implements LogHandler {

    private final LogFormatter formatter;
    private final BufferedWriter writer;

    private boolean closed;

    public FileLogHandler(Path path, LogFormatter formatter) throws IOException {
        Objects.requireNonNull(path, "path");
        this.formatter = Objects.requireNonNull(formatter, "formatter");

        Path parent = path.toAbsolutePath().getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        this.writer = new BufferedWriter(new OutputStreamWriter(
                Files.newOutputStream(path, StandardOpenOption.CREATE, StandardOpenOption.APPEND),
                StandardCharsets.UTF_8));
    }

    @Override
    public synchronized void publish(LogEvent event) {
        Objects.requireNonNull(event, "event");
        ensureOpen();

        try {
            writer.write(formatter.format(event));
            writer.newLine();
            writer.flush();
        } catch (IOException exception) {
            throw new LogFileException("Failed to write log event", exception);
        }
    }

    @Override
    public synchronized void flush() {
        ensureOpen();

        try {
            writer.flush();
        } catch (IOException exception) {
            throw new LogFileException("Failed to flush log file", exception);
        }
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }

        try {
            writer.close();
        } catch (IOException exception) {
            throw new LogFileException("Failed to close log file", exception);
        } finally {
            closed = true;
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("File log handler is closed");
        }
    }
}
