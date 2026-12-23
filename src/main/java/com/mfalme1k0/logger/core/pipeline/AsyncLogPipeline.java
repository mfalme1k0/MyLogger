package com.mfalme1k0.logger.core.pipeline;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Asynchronous event pipeline with a bounded queue and a single worker
 * thread. Threshold filtering happens on the calling thread; accepted
 * events are handed to the worker which dispatches them to handlers in
 * registration order.
 *
 * <p>Handler failures are isolated. {@link #flush()} waits until the queue
 * is drained and every handler has been flushed. {@link #close()} stops
 * accepting events, drains remaining work, closes handlers, and joins the
 * worker.
 */
public final class AsyncLogPipeline implements LogPipeline {

    private static final LogEvent POISON = new LogEvent(
            java.time.Instant.EPOCH,
            LogLevel.ERROR,
            "__pipeline__",
            "__poison__",
            null,
            "pipeline"
    );

    private volatile LogLevel threshold;
    private final CopyOnWriteArrayList<LogHandler> handlers;
    private final BlockingQueue<LogEvent> queue;
    private final OverflowPolicy overflowPolicy;
    private final Thread worker;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicLong dropped = new AtomicLong(0);

    public AsyncLogPipeline(
            LogLevel threshold,
            List<LogHandler> handlers,
            int queueCapacity,
            OverflowPolicy overflowPolicy
    ) {
        this.threshold = Objects.requireNonNull(threshold, "threshold");
        Objects.requireNonNull(handlers, "handlers");
        this.overflowPolicy = Objects.requireNonNull(overflowPolicy, "overflowPolicy");

        if (queueCapacity < 1) {
            throw new IllegalArgumentException("queueCapacity must be >= 1");
        }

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
        this.queue = new ArrayBlockingQueue<>(queueCapacity);

        this.worker = new Thread(this::runWorker, "mylogger-async-worker");
        this.worker.setDaemon(true);
        this.worker.start();
    }

    public AsyncLogPipeline(LogLevel threshold, List<LogHandler> handlers) {
        this(threshold, handlers, 1024, OverflowPolicy.BLOCK);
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

        if (closed.get()) {
            return;
        }

        if (!threshold.allows(event.level())) {
            return;
        }

        if (overflowPolicy == OverflowPolicy.BLOCK) {
            try {
                while (!closed.get()) {
                    if (queue.offer(event, 50, TimeUnit.MILLISECONDS)) {
                        return;
                    }
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
            return;
        }

        if (!queue.offer(event)) {
            long total = dropped.incrementAndGet();
            System.err.println(
                    "[MyLogger] async queue full; dropped event at level "
                            + event.level() + " (total dropped=" + total + ")");
        }
    }

    public boolean isEnabled(LogLevel level) {
        if (closed.get()) {
            return false;
        }
        return threshold.allows(level);
    }

    @Override
    public LogLevel getThreshold() {
        return threshold;
    }

    @Override
    public void setThreshold(LogLevel threshold) {
        Objects.requireNonNull(threshold, "threshold");
        if (closed.get()) {
            throw new IllegalStateException("Logging pipeline is closed");
        }
        this.threshold = threshold;
    }


    public long droppedCount() {
        return dropped.get();
    }

    /**
     * Waits until every queued event has been dispatched, then flushes
     * handlers. No-op after {@link #close()}.
     */
    public void flush() {
        if (closed.get()) {
            return;
        }

        awaitDrain(5_000);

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
     * Stops accepting events, drains the queue, closes registered handlers,
     * and joins the worker thread. Idempotent.
     */
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }

        // Signal the worker to finish after draining.
        try {
            queue.put(POISON);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            worker.interrupt();
        }

        try {
            worker.join(10_000);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }

        List<LogHandler> toClose;
        synchronized (this) {
            toClose = new ArrayList<>(handlers);
            handlers.clear();
        }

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
        return closed.get();
    }

    private void runWorker() {
        try {
            while (true) {
                LogEvent event = queue.take();
                if (event == POISON) {
                    // Drain any residual non-poison events (should be empty).
                    LogEvent residual;
                    while ((residual = queue.poll()) != null) {
                        if (residual != POISON) {
                            dispatch(residual);
                        }
                    }
                    return;
                }
                dispatch(event);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void dispatch(LogEvent event) {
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

    private void awaitDrain(long timeoutMillis) {
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        while (!queue.isEmpty() && System.nanoTime() < deadline) {
            try {
                Thread.sleep(5);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void ensureOpen() {
        if (closed.get()) {
            throw new IllegalStateException("Logging pipeline is closed");
        }
    }
}
