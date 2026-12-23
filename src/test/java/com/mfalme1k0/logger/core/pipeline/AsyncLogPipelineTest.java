package com.mfalme1k0.logger.core.pipeline;

import com.mfalme1k0.logger.api.Logger;
import com.mfalme1k0.logger.api.LoggerContext;
import com.mfalme1k0.logger.api.LoggerFactory;
import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class AsyncLogPipelineTest {

    @Test
    void deliversEventsThroughWorkerInOrder() throws Exception {
        RecordingHandler handler = new RecordingHandler();
        AsyncLogPipeline pipeline = new AsyncLogPipeline(
                LogLevel.INFO, List.of(handler), 64, OverflowPolicy.BLOCK);

        try {
            for (int i = 0; i < 50; i++) {
                pipeline.publish(event("m" + i));
            }
            pipeline.flush();

            assertEquals(50, handler.messages.size());
            for (int i = 0; i < 50; i++) {
                assertEquals("m" + i, handler.messages.get(i));
            }
        } finally {
            pipeline.close();
        }
    }

    @Test
    void dropPolicyIncrementsDroppedCountWhenQueueIsFull() throws Exception {
        CountDownLatch hold = new CountDownLatch(1);
        LogHandler blocking = event -> {
            try {
                hold.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        AsyncLogPipeline pipeline = new AsyncLogPipeline(
                LogLevel.INFO, List.of(blocking), 2, OverflowPolicy.DROP);

        try {
            // Fill the queue while the worker is blocked on the first event.
            pipeline.publish(event("a"));
            // Give the worker a moment to take the first event and block.
            Thread.sleep(30);
            pipeline.publish(event("b"));
            pipeline.publish(event("c"));
            // Queue capacity 2; further offers should drop.
            pipeline.publish(event("d"));
            pipeline.publish(event("e"));

            assertTrue(pipeline.droppedCount() >= 1);
        } finally {
            hold.countDown();
            pipeline.close();
        }
    }

    @Test
    void closeDrainsRemainingEventsAndStopsLogging() throws Exception {
        RecordingHandler handler = new RecordingHandler();
        AsyncLogPipeline pipeline = new AsyncLogPipeline(
                LogLevel.INFO, List.of(handler), 128, OverflowPolicy.BLOCK);

        for (int i = 0; i < 20; i++) {
            pipeline.publish(event("x" + i));
        }
        pipeline.close();

        assertEquals(20, handler.messages.size());
        assertFalse(pipeline.isEnabled(LogLevel.INFO));
        pipeline.publish(event("after-close"));
        assertEquals(20, handler.messages.size());
    }

    @Test
    void factoryAsyncContextWorksEndToEnd() throws Exception {
        RecordingHandler handler = new RecordingHandler();
        LoggerContext ctx = LoggerFactory.createAsyncContext(
                "async-app", LogLevel.DEBUG, List.of(handler), 64, OverflowPolicy.BLOCK);
        try {
            Logger logger = ctx.logger();
            logger.debug("one");
            logger.info("two");
            ctx.flush();
            assertEquals(List.of("one", "two"), handler.messages);
        } finally {
            ctx.close();
        }
    }

    @Test
    void rejectsInvalidCapacity() {
        assertThrows(IllegalArgumentException.class, () ->
                new AsyncLogPipeline(LogLevel.INFO, List.of(), 0, OverflowPolicy.BLOCK));
    }

    @Test
    void handlerFailureDoesNotStopWorker() throws Exception {
        AtomicInteger good = new AtomicInteger();
        LogHandler failing = event -> {
            throw new RuntimeException("boom");
        };
        LogHandler recording = event -> good.incrementAndGet();

        AsyncLogPipeline pipeline = new AsyncLogPipeline(
                LogLevel.INFO, List.of(failing, recording), 32, OverflowPolicy.BLOCK);
        try {
            pipeline.publish(event("a"));
            pipeline.publish(event("b"));
            pipeline.flush();
            assertEquals(2, good.get());
        } finally {
            pipeline.close();
        }
    }

    private static LogEvent event(String message) {
        return new LogEvent(
                Instant.now(), LogLevel.INFO, "logger", message, null, "main");
    }

    private static final class RecordingHandler implements LogHandler {
        final List<String> messages = new CopyOnWriteArrayList<>();

        @Override
        public void publish(LogEvent event) {
            messages.add(event.message());
        }
    }
}
