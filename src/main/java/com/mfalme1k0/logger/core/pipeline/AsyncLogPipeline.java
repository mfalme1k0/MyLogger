package com.mfalme1k0.logger.core.pipeline;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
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

    private volatile LogLevel threshold;
    private final CopyOnWriteArrayList<LogHandler> handlers;
    private final BlockingQueue<Object> queue; // LogEvent, or CountDownLatch from flush()
    private final OverflowPolicy overflowPolicy;
    private final Thread worker;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicLong dropped = new AtomicLong(0);
    // Callers currently inside publish() or flush(); the worker outlives them.
    private final AtomicInteger activeCallers = new AtomicInteger();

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

        activeCallers.incrementAndGet();
        try {
            if (closed.get() || !threshold.allows(event.level())) {
                return;
            }
            if (!enqueue(event)) {
                long total = dropped.incrementAndGet();
                System.err.println(
                        "[MyLogger] async event not queued; dropped event at level "
                                + event.level() + " (total dropped=" + total + ")");
            }
        } finally {
            activeCallers.decrementAndGet();
        }
    }

    private boolean enqueue(LogEvent event) {
        // Non-blocking attempt first, so an interrupted caller still logs.
        if (queue.offer(event)) {
            return true;
        }
        // The worker must never wait for space that only it can free.
        if (overflowPolicy == OverflowPolicy.DROP || Thread.currentThread() == worker) {
            return false;
        }
        try {
            while (!closed.get() && worker.isAlive()) {
                if (queue.offer(event, 50, TimeUnit.MILLISECONDS)) {
                    return true;
                }
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        return false;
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
     * Waits (up to 5 seconds) until every event queued before this call has
     * been dispatched and handlers have been flushed. No-op after
     * {@link #close()}.
     */
    public void flush() {
        if (Thread.currentThread() == worker) {
            flushHandlers();
            return;
        }

        activeCallers.incrementAndGet();
        try {
            if (closed.get()) {
                return;
            }
            CountDownLatch done = new CountDownLatch(1);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            if (!queue.offer(done, 5, TimeUnit.SECONDS)
                    || !done.await(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)) {
                System.err.println("[MyLogger] flush timed out");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } finally {
            activeCallers.decrementAndGet();
        }
    }

    /**
     * Stops accepting events. The worker drains the queue and then closes the
     * handlers. Waits up to 10 seconds for that, even if the caller is
     * interrupted; after that the worker carries on in the background (it is a
     * daemon thread, so JVM exit can still cut it off). Idempotent.
     */
    public void close() {
        if (!closed.compareAndSet(false, true) || Thread.currentThread() == worker) {
            return;
        }

        boolean interrupted = false;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        long remaining;
        while (worker.isAlive() && (remaining = deadline - System.nanoTime()) > 0) {
            try {
                TimeUnit.NANOSECONDS.timedJoin(worker, remaining);
            } catch (InterruptedException ex) {
                interrupted = true;
            }
        }
        if (worker.isAlive()) {
            System.err.println("[MyLogger] close timed out; still draining");
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    public boolean isClosed() {
        return closed.get();
    }

    private void runWorker() {
        // Order matters: closed, then active callers, then the queue.
        while (!(closed.get() && activeCallers.get() == 0 && queue.isEmpty())) {
            try {
                Object item = queue.poll(50, TimeUnit.MILLISECONDS);
                if (item instanceof LogEvent event) {
                    dispatch(event);
                } else if (item instanceof CountDownLatch done) {
                    flushHandlers();
                    done.countDown();
                }
            } catch (InterruptedException ignored) {
                // A handler may leave the interrupt flag set; keep running.
            }
        }
        closeHandlers();
    }

    private void dispatch(LogEvent event) {
        for (LogHandler handler : handlers) {
            try {
                handler.publish(event);
            } catch (Throwable ex) { // an Error must not kill the worker
                report(handler, "publish", ex);
            }
        }
    }

    private void flushHandlers() {
        for (LogHandler handler : handlers) {
            try {
                handler.flush();
            } catch (Throwable ex) {
                report(handler, "flush", ex);
            }
        }
    }

    private void closeHandlers() {
        List<LogHandler> toClose;
        synchronized (this) {
            toClose = new ArrayList<>(handlers);
            handlers.clear();
        }
        for (LogHandler handler : toClose) {
            try {
                handler.close();
            } catch (Throwable ex) {
                report(handler, "close", ex);
            }
        }
    }

    private static void report(LogHandler handler, String action, Throwable ex) {
        System.err.println("[MyLogger] handler " + handler.getClass().getName()
                + " failed to " + action + ": " + ex);
    }

    private void ensureOpen() {
        if (closed.get()) {
            throw new IllegalStateException("Logging pipeline is closed");
        }
    }
}
