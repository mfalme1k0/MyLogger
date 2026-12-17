package com.mfalme1k0.logger.core.pipeline;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SynchronousLogPipelineTest {

    @Test
    void shouldDispatchEventAtConfiguredThreshold() {
        RecordingHandler handler = new RecordingHandler();
        SynchronousLogPipeline pipeline =
                new SynchronousLogPipeline(LogLevel.INFO, List.of(handler));

        LogEvent event = createEvent(LogLevel.INFO);

        pipeline.publish(event);

        assertEquals(List.of(event), handler.events);
    }

    @Test
    void shouldDispatchEventsAboveConfiguredThreshold() {
        RecordingHandler handler = new RecordingHandler();
        SynchronousLogPipeline pipeline =
                new SynchronousLogPipeline(LogLevel.INFO, List.of(handler));

        LogEvent event = createEvent(LogLevel.ERROR);

        pipeline.publish(event);

        assertEquals(List.of(event), handler.events);
    }

    @Test
    void shouldRejectEventsBelowConfiguredThreshold() {
        RecordingHandler handler = new RecordingHandler();
        SynchronousLogPipeline pipeline =
                new SynchronousLogPipeline(LogLevel.INFO, List.of(handler));

        pipeline.publish(createEvent(LogLevel.DEBUG));

        assertTrue(handler.events.isEmpty());
    }

    @Test
    void shouldRejectAllEventsWhenThresholdIsOff() {
        RecordingHandler handler = new RecordingHandler();
        SynchronousLogPipeline pipeline =
                new SynchronousLogPipeline(LogLevel.OFF, List.of(handler));

        pipeline.publish(createEvent(LogLevel.ERROR));

        assertTrue(handler.events.isEmpty());
    }

    @Test
    void shouldDispatchAcceptedEventsToAllHandlersInOrder() {
        RecordingHandler first = new RecordingHandler();
        RecordingHandler second = new RecordingHandler();

        SynchronousLogPipeline pipeline = new SynchronousLogPipeline(
                LogLevel.TRACE,
                List.of(first, second)
        );

        LogEvent event = createEvent(LogLevel.INFO);

        pipeline.publish(event);

        assertEquals(List.of(event), first.events);
        assertEquals(List.of(event), second.events);
    }

    @Test
    void shouldPropagateHandlerFailureAndStopDispatch() {
        RuntimeException failure = new RuntimeException("Handler failed");
        RecordingHandler first = new RecordingHandler();
        LogHandler failing = event -> {
            throw failure;
        };
        RecordingHandler last = new RecordingHandler();

        SynchronousLogPipeline pipeline = new SynchronousLogPipeline(
                LogLevel.TRACE,
                List.of(first, failing, last)
        );

        assertSame(
                failure,
                assertThrows(
                        RuntimeException.class,
                        () -> pipeline.publish(createEvent(LogLevel.INFO))
                )
        );

        assertEquals(1, first.events.size());
        assertTrue(last.events.isEmpty());
    }

    @Test
    void shouldRejectNullEvent() {
        SynchronousLogPipeline pipeline =
                new SynchronousLogPipeline(LogLevel.INFO, List.of());

        assertThrows(
                NullPointerException.class,
                () -> pipeline.publish(null)
        );
    }

    @Test
    void shouldRejectNullThreshold() {
        assertThrows(
                NullPointerException.class,
                () -> new SynchronousLogPipeline(null, List.of())
        );
    }

    @Test
    void shouldRejectNullHandlerList() {
        assertThrows(
                NullPointerException.class,
                () -> new SynchronousLogPipeline(LogLevel.INFO, null)
        );
    }

    @Test
    void shouldRejectNullHandler() {
        assertThrows(
                NullPointerException.class,
                () -> new SynchronousLogPipeline(
                        LogLevel.INFO,
                        java.util.Arrays.asList((LogHandler) null)
                )
        );
    }

    private static LogEvent createEvent(LogLevel level) {
        return new LogEvent(
                Instant.parse("2026-12-17T10:00:00Z"),
                level,
                "com.example.Application",
                "Application started",
                null,
                "main"
        );
    }

    private static final class RecordingHandler implements LogHandler {

        private final List<LogEvent> events = new ArrayList<>();

        @Override
        public void publish(LogEvent event) {
            events.add(event);
        }
    }
}
