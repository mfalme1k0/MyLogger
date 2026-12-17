package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LoggerFactoryTest {

    private static final String LOGGER_NAME = "com.example.Application";
    private static final String MESSAGE = "Application started";

    @Test
    void shouldCreateLoggerWithConfiguredName() {
        Logger logger = LoggerFactory.create(
                LOGGER_NAME,
                LogLevel.INFO,
                List.of(new RecordingHandler())
        );

        assertEquals(LOGGER_NAME, logger.name());
    }

    @Test
    void shouldDispatchAcceptedEvents() {
        RecordingHandler handler = new RecordingHandler();

        Logger logger = LoggerFactory.create(
                LOGGER_NAME,
                LogLevel.INFO,
                List.of(handler)
        );

        logger.info(MESSAGE);

        assertEquals(1, handler.events.size());

        LogEvent event = handler.events.getFirst();

        assertEquals(LogLevel.INFO, event.level());
        assertEquals(LOGGER_NAME, event.loggerName());
        assertEquals(MESSAGE, event.message());
    }

    @Test
    void shouldFilterEventsBelowConfiguredThreshold() {
        RecordingHandler handler = new RecordingHandler();

        Logger logger = LoggerFactory.create(
                LOGGER_NAME,
                LogLevel.WARN,
                List.of(handler)
        );

        logger.info(MESSAGE);

        assertTrue(handler.events.isEmpty());
    }

    @Test
    void shouldDispatchAcceptedEventsToAllConfiguredHandlers() {
        RecordingHandler first = new RecordingHandler();
        RecordingHandler second = new RecordingHandler();

        Logger logger = LoggerFactory.create(
                LOGGER_NAME,
                LogLevel.TRACE,
                List.of(first, second)
        );

        logger.error(MESSAGE);

        assertEquals(1, first.events.size());
        assertEquals(1, second.events.size());
        assertEquals(first.events.getFirst(), second.events.getFirst());
    }

    @Test
    void shouldRejectNullLoggerName() {
        assertThrows(
                NullPointerException.class,
                () -> LoggerFactory.create(
                        null,
                        LogLevel.INFO,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectBlankLoggerName() {
        assertThrows(
                IllegalArgumentException.class,
                () -> LoggerFactory.create(
                        " ",
                        LogLevel.INFO,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectNullThreshold() {
        assertThrows(
                NullPointerException.class,
                () -> LoggerFactory.create(
                        LOGGER_NAME,
                        null,
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectNullHandlerList() {
        assertThrows(
                NullPointerException.class,
                () -> LoggerFactory.create(
                        LOGGER_NAME,
                        LogLevel.INFO,
                        null
                )
        );
    }

    @Test
    void shouldRejectNullHandler() {
        assertThrows(
                NullPointerException.class,
                () -> LoggerFactory.create(
                        LOGGER_NAME,
                        LogLevel.INFO,
                        java.util.Arrays.asList((LogHandler) null)
                )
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
