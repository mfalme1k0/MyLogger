package com.mfalme1k0.logger.core.pipeline;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Synchronous event pipeline: threshold filtering, ordered multi-handler
 * dispatch, runtime registry mutation, and coordinated flush/close.
 *
 * <p>Publication iterates a stable snapshot of the registry. Handler failures
 * are isolated so one broken destination does not stop the others or the
 * calling application. After {@link #close()}, publication and registration
 * are rejected; {@link #isEnabled} reports every level as disabled.
 */
public final class SynchronousLogPipeline implements LogPipeline {

    private volatile LogLevel threshold;
    private final CopyOnWriteArrayList<LogHandler> handlers;

    private volatile boolean closed;

    public SynchronousLogPipeline(
            LogLevel threshold,
            List<LogHandler> handlers
    ) {
        this.threshold = Objects.requireNonNull(threshold, "threshold");
        Objects.requireNonNull(handlers, "handlers");

        // Validate nulls and duplicates without List.contains(null), which
        // throws on immutable lists in recent JDKs.
        for (int i = 0; i < handlers.size(); i++) {
            LogHandler candidate = handlers.get(i);
            if (candidate == null) {
                throw new NullPointerException("handlers must not contain null");
            }
            for (int j = i + 1; j < handlers.size(); j++) {
                if (candidate == handlers.get(j)) {
                    throw new IllegalArgumentException(
                            "Handler is already registered"
                    );
                }
            }
        }

        this.handlers = new CopyOnWriteArrayList<>(handlers);
    }

    public synchronized void addHandler(LogHandler handler) {
        Objects.requireNonNull(handler, "handler");
        ensureOpen();

        for (LogHandler existing : handlers) {
            if (existing == handler) {
                throw new IllegalArgumentException(
                        "Handler is already registered"
                );
            }
        }

        handlers.add(handler);
    }

    public synchronized boolean removeHandler(LogHandler handler) {
        Objects.requireNonNull(handler, "handler");
        ensureOpen();

        for (int i = 0; i < handlers.size(); i++) {
            if (handlers.get(i) == handler) {
                handlers.remove(i);
                return true;
            }
        }

        return false;
    }

    public void publish(LogEvent event) {
        Objects.requireNonNull(event, "event");

        if (closed) {
            return;
        }

        if (!threshold.allows(event.level())) {
            return;
        }

        for (LogHandler handler : handlers) {
            try {
                handler.publish(event);
            } catch (RuntimeException ex) {
                System.err.println(
                        "[MyLogger] handler " + handler.getClass().getName()
                                + " failed to publish event at level " + event.level()
                                + ": " + ex);
            }
        }
    }

    public boolean isEnabled(LogLevel level) {
        if (closed) {
            return false;
        }
        return threshold.allows(level);
    }

    @Override
    public LogLevel getThreshold() {
        return threshold;
    }

    @Override
    public synchronized void setThreshold(LogLevel threshold) {
        Objects.requireNonNull(threshold, "threshold");
        ensureOpen();
        this.threshold = threshold;
    }


    /**
     * Flushes every currently registered handler. Harmless after
     * {@link #close()}. Handler flush failures are isolated.
     */
    public void flush() {
        if (closed) {
            return;
        }

        for (LogHandler handler : handlers) {
            try {
                handler.flush();
            } catch (RuntimeException ex) {
                System.err.println(
                        "[MyLogger] handler " + handler.getClass().getName()
                                + " failed to flush: " + ex);
            }
        }
    }

    /**
     * Closes every handler currently registered with this pipeline and stops
     * further logging and registration. Handlers that were removed earlier
     * are not closed. Safe to call more than once. Continues closing remaining
     * handlers if one throws.
     */
    public synchronized void close() {
        if (closed) {
            return;
        }

        closed = true;

        // Snapshot and clear so concurrent publishers see an empty registry
        // after the closed flag is set, and so we only close what we owned.
        List<LogHandler> toClose = new ArrayList<>(handlers);
        handlers.clear();

        for (LogHandler handler : toClose) {
            try {
                handler.close();
            } catch (RuntimeException ex) {
                System.err.println(
                        "[MyLogger] handler " + handler.getClass().getName()
                                + " failed to close: " + ex);
            }
        }
    }

    public boolean isClosed() {
        return closed;
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Logging pipeline is closed");
        }
    }
}
