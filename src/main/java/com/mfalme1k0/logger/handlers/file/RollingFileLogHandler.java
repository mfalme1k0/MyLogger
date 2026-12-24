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
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/**
 * Appends formatted events to a file and rolls to an archive when the active
 * file reaches a configured size. Archives are named
 * {@code <name>.<n><ext>} where {@code n} starts at 1 and increases.
 *
 * <p>Example: {@code app.log} rolls to {@code app.1.log}, then
 * {@code app.2.log}, and so on. Existing archives are never overwritten;
 * the next free index is chosen.
 */
public final class RollingFileLogHandler implements LogHandler {

    private final Path path;
    private final LogFormatter formatter;
    private final long maxBytes;

    private BufferedWriter writer;
    private long bytesWritten;
    private boolean closed;

    public RollingFileLogHandler(Path path, LogFormatter formatter, long maxBytes)
            throws IOException {
        this.path = Objects.requireNonNull(path, "path").toAbsolutePath();
        this.formatter = Objects.requireNonNull(formatter, "formatter");
        if (maxBytes < 1) {
            throw new IllegalArgumentException("maxBytes must be >= 1");
        }
        this.maxBytes = maxBytes;

        Path parent = this.path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        openWriter();
    }

    @Override
    public synchronized void publish(LogEvent event) {
        Objects.requireNonNull(event, "event");
        ensureOpen();

        try {
            if (writer == null) {
                openWriter(); // recover from an earlier failed roll
            }
            String line = formatter.format(event);
            // + line separator length once written
            byte[] encoded = (line + System.lineSeparator())
                    .getBytes(StandardCharsets.UTF_8);

            if (bytesWritten > 0 && bytesWritten + encoded.length > maxBytes) {
                roll();
            }

            writer.write(line);
            writer.newLine();
            writer.flush();
            bytesWritten += encoded.length;
        } catch (IOException exception) {
            throw new LogFileException("Failed to write log event", exception);
        }
    }

    @Override
    public synchronized void flush() {
        ensureOpen();
        if (writer == null) {
            return;
        }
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
            if (writer != null) {
                writer.close();
            }
        } catch (IOException exception) {
            throw new LogFileException("Failed to close log file", exception);
        } finally {
            closed = true;
            writer = null;
        }
    }

    private void roll() throws IOException {
        writer.close();
        writer = null;

        if (Files.exists(path)) { // may have been removed externally
            int index = 1;
            Path archive;
            do {
                archive = archivePath(index++);
            } while (Files.exists(archive));

            try {
                Files.move(path, archive, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException exception) {
                // Keep logging to the current file; the next write retries.
                System.err.println("[MyLogger] failed to roll " + path + ": " + exception);
            }
        }
        openWriter();
    }

    private Path archivePath(int index) {
        String fileName = path.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        String archiveName;
        if (dot > 0) {
            archiveName = fileName.substring(0, dot) + "." + index + fileName.substring(dot);
        } else {
            archiveName = fileName + "." + index;
        }
        Path parent = path.getParent();
        return parent == null ? Path.of(archiveName) : parent.resolve(archiveName);
    }

    private void openWriter() throws IOException {
        long existing = Files.exists(path) ? Files.size(path) : 0L;
        this.writer = new BufferedWriter(new OutputStreamWriter(
                Files.newOutputStream(path, StandardOpenOption.CREATE, StandardOpenOption.APPEND),
                StandardCharsets.UTF_8));
        this.bytesWritten = existing;
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Rolling file log handler is closed");
        }
    }
}
