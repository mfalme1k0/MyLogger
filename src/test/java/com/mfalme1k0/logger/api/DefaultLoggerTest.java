package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.pipeline.SynchronousLogPipeline;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DefaultLoggerTest {

    private static final String LOGGER_NAME = "com.example.Application";
    private static final String MESSAGE = "Application started";

    @Test
    void shouldExposeLoggerName() {
        DefaultLogger logger = createLogger(new RecordingHandler());

        assertEquals(LOGGER_NAME, logger.name());
    }

    @Test
    void shouldPublishTraceEvent() {
        assertLogEvent(LogLevel.TRACE, logger -> logger.trace(MESSAGE));
    }

    @Test
    void shouldPublishDebugEvent() {
        assertLogEvent(LogLevel.DEBUG, logger -> logger.debug(MESSAGE));
    }

    @Test
    void shouldPublishInfoEvent() {
        assertLogEvent(LogLevel.INFO, logger -> logger.info(MESSAGE));
    }

    @Test
    void shouldPublishWarnEvent() {
        assertLogEvent(LogLevel.WARN, logger -> logger.warn(MESSAGE));
    }

    @Test
    void shouldPublishErrorEvent() {
        assertLogEvent(LogLevel.ERROR, logger -> logger.error(MESSAGE));
    }

    @Test
    void shouldPreserveThrowableForEveryLevel() {
        RecordingHandler handler = new RecordingHandler();
        DefaultLogger logger = createLogger(handler);
        RuntimeException failure = new RuntimeException("Something failed");

        logger.trace(MESSAGE, failure);
        logger.debug(MESSAGE, failure);
        logger.info(MESSAGE, failure);
        logger.warn(MESSAGE, failure);
        logger.error(MESSAGE, failure);

        assertEquals(5, handler.events.size());

        for (LogEvent event : handler.events) {
            assertSame(failure, event.throwable());
        }
    }

    @Test
    void shouldCaptureTimestampAndCallingThreadName() {
        RecordingHandler handler = new RecordingHandler();
        DefaultLogger logger = createLogger(handler);

        logger.info(MESSAGE);

        LogEvent event = handler.events.getFirst();

        assertNotNull(event.timestamp());
        assertEquals(Thread.currentThread().getName(), event.threadName());
    }

    @Test
    void shouldRejectNullLoggerName() {
        assertThrows(
                NullPointerException.class,
                () -> new DefaultLogger(null, createPipeline(new RecordingHandler()))
        );
    }

    @Test
    void shouldRejectBlankLoggerName() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new DefaultLogger("   ", createPipeline(new RecordingHandler()))
        );
    }

    @Test
    void shouldRejectNullPipeline() {
        assertThrows(
                NullPointerException.class,
                () -> new DefaultLogger(LOGGER_NAME, null)
        );
    }

    private static void assertLogEvent(
            LogLevel expectedLevel,
            LoggerCall loggerCall
    ) {
        RecordingHandler handler = new RecordingHandler();
        DefaultLogger logger = createLogger(handler);

        loggerCall.execute(logger);

        assertEquals(1, handler.events.size());

        LogEvent event = handler.events.getFirst();

        assertEquals(expectedLevel, event.level());
        assertEquals(LOGGER_NAME, event.loggerName());
        assertEquals(MESSAGE, event.message());
        assertNotNull(event.timestamp());
        assertEquals(Thread.currentThread().getName(), event.threadName());
        assertNull(event.throwable());
    }

    private static DefaultLogger createLogger(RecordingHandler handler) {
        return new DefaultLogger(LOGGER_NAME, createPipeline(handler));
    }

    private static SynchronousLogPipeline createPipeline(LogHandler handler) {
        return new SynchronousLogPipeline(LogLevel.TRACE, List.of(handler));
    }

    @FunctionalInterface
    private interface LoggerCall {
        void execute(Logger logger);
    }

    private static final class RecordingHandler implements LogHandler {

        private final List<LogEvent> events = new ArrayList<>();

        @Override
        public void publish(LogEvent event) {
            events.add(event);
        }
    }
}
