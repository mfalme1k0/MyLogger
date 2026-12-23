package com.mfalme1k0.logger.handlers.rate;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Allows at most {@code permitsPerSecond} events through to the delegate,
 * measured over rolling one-second windows. Excess events are dropped
 * silently (a counter is available via {@link #droppedCount()}).
 */
public final class RateLimitHandler implements LogHandler {

    private final LogHandler delegate;
    private final long permitsPerSecond;

    private final AtomicLong windowStartMs = new AtomicLong(System.currentTimeMillis());
    private final AtomicLong countInWindow = new AtomicLong(0);
    private final AtomicLong dropped = new AtomicLong(0);

    public RateLimitHandler(LogHandler delegate, long permitsPerSecond) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        if (permitsPerSecond < 1) {
            throw new IllegalArgumentException("permitsPerSecond must be >= 1");
        }
        this.permitsPerSecond = permitsPerSecond;
    }

    @Override
    public void publish(LogEvent event) {
        Objects.requireNonNull(event, "event");
        if (!tryAcquire()) {
            dropped.incrementAndGet();
            return;
        }
        delegate.publish(event);
    }

    @Override
    public void flush() {
        delegate.flush();
    }

    @Override
    public void close() {
        delegate.close();
    }

    public long droppedCount() {
        return dropped.get();
    }

    private boolean tryAcquire() {
        long now = System.currentTimeMillis();
        long start = windowStartMs.get();
        if (now - start >= 1000L) {
            if (windowStartMs.compareAndSet(start, now)) {
                countInWindow.set(0);
            }
        }
        long current = countInWindow.incrementAndGet();
        return current <= permitsPerSecond;
    }
}
