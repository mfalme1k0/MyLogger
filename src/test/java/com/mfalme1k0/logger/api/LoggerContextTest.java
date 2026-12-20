
package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class LoggerContextTest {

    @Test
    void shouldExposeLoggerCreatedByContext() {
        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of()
        );

        assertEquals("application", context.logger().name());
    }

    @Test
    void shouldRegisterHandlerAtRuntime() {
        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of()
        );

        RecordingHandler handler = new RecordingHandler();

        context.addHandler(handler);
        context.logger().info("Database initialized");

        assertEquals(1, handler.events.size());
        assertEquals(
                "Database initialized",
                handler.events.getFirst().message()
        );
    }

    @Test
    void shouldNotDispatchEventsCreatedBeforeHandlerRegistration() {
        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of()
        );

        RecordingHandler handler = new RecordingHandler();

        context.logger().info("Before registration");

        context.addHandler(handler);

        context.logger().info("After registration");

        assertEquals(1, handler.events.size());
        assertEquals(
                "After registration",
                handler.events.getFirst().message()
        );
    }

    @Test
    void shouldRemoveRegisteredHandler() {
        RecordingHandler handler = new RecordingHandler();

        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of(handler)
        );

        assertTrue(context.removeHandler(handler));

        context.logger().info("After removal");

        assertTrue(handler.events.isEmpty());
    }

    @Test
    void shouldReturnFalseWhenRemovingUnregisteredHandler() {
        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of()
        );

        assertFalse(context.removeHandler(new RecordingHandler()));
    }

    @Test
    void shouldRejectDuplicateHandlerInstance() {
        RecordingHandler handler = new RecordingHandler();

        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of(handler)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> context.addHandler(handler)
        );
    }

    @Test
    void shouldAllowDifferentHandlerInstancesOfSameType() {
        RecordingHandler first = new RecordingHandler();
        RecordingHandler second = new RecordingHandler();

        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of(first)
        );

        assertDoesNotThrow(() -> context.addHandler(second));

        context.logger().info("Test");

        assertEquals(1, first.events.size());
        assertEquals(1, second.events.size());
    }

    @Test
    void shouldRejectNullHandlerDuringRegistration() {
        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of()
        );

        assertThrows(
                NullPointerException.class,
                () -> context.addHandler(null)
        );
    }

    @Test
    void shouldRejectNullHandlerDuringRemoval() {
        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of()
        );

        assertThrows(
                NullPointerException.class,
                () -> context.removeHandler(null)
        );
    }

    @Test
    void shouldRemoveExactHandlerInstanceWhenHandlersAreEqual() {
        EqualRecordingHandler first = new EqualRecordingHandler();
        EqualRecordingHandler second = new EqualRecordingHandler();

        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of(first)
        );

        context.addHandler(second);

        assertTrue(context.removeHandler(second));

        context.logger().info("Test");

        assertEquals(1, first.events.size());
        assertTrue(second.events.isEmpty());
    }

    @Test
    void shouldPreventConcurrentDuplicateRegistration() throws Exception {
        RecordingHandler handler = new RecordingHandler();

        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of()
        );

        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<Boolean> first = executor.submit(() -> {
                start.await();
                return register(context, handler);
            });

            Future<Boolean> second = executor.submit(() -> {
                start.await();
                return register(context, handler);
            });

            start.countDown();

            assertNotEquals(first.get(), second.get());
        }
    }

    @Test
    void shouldAllowConcurrentPublicationAndHandlerChanges() throws Exception {
        LoggerContext context = LoggerFactory.createContext(
                "application",
                LogLevel.INFO,
                List.of(new RecordingHandler())
        );

        AtomicBoolean running = new AtomicBoolean(true);
        AtomicInteger published = new AtomicInteger();
        CountDownLatch publishing1 = new CountDownLatch(1);

        RecordingHandler dynamicHandler = new RecordingHandler();

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<?> publishing = executor.submit(() -> {
                while (running.get()) {
                    context.logger().info("Concurrent event");
                    published.incrementAndGet();
                    publishing1.countDown();
                }
            });

            Future<?> modifying = executor.submit(() -> {
                publishing1.await();
                for (int i = 0; i < 500; i++) {
                    context.addHandler(dynamicHandler);
                    context.removeHandler(dynamicHandler);
                }
                return null;
            });

            modifying.get();
            running.set(false);
            publishing.get();
        }

        assertTrue(published.get() > 0);
    }
    private boolean register(
            LoggerContext context,
            LogHandler handler
    ) {
        try {
            context.addHandler(handler);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static class RecordingHandler implements LogHandler {

        protected final List<LogEvent> events = new ArrayList<>();

        @Override
        public void publish(LogEvent event) {
            events.add(event);
        }
    }

    private static final class EqualRecordingHandler
            extends RecordingHandler {

        @Override
        public boolean equals(Object other) {
            return other instanceof EqualRecordingHandler;
        }

        @Override
        public int hashCode() {
            return 1;
        }
    }
}
