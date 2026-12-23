package com.mfalme1k0.logger.handlers.filter;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LevelFilterHandlerTest {

    @Test
    void forwardsOnlyEventsAtOrAboveMinimum() {
        Recording delegate = new Recording();
        LevelFilterHandler filter = new LevelFilterHandler(delegate, LogLevel.WARN);

        filter.publish(event(LogLevel.INFO, "skip"));
        filter.publish(event(LogLevel.WARN, "keep"));
        filter.publish(event(LogLevel.ERROR, "keep2"));

        assertEquals(List.of("keep", "keep2"), delegate.messages);
    }

    @Test
    void flushAndCloseDelegate() {
        Recording delegate = new Recording();
        LevelFilterHandler filter = new LevelFilterHandler(delegate, LogLevel.INFO);
        filter.flush();
        filter.close();
        assertEquals(1, delegate.flushes);
        assertEquals(1, delegate.closes);
    }

    private static LogEvent event(LogLevel level, String message) {
        return new LogEvent(Instant.now(), level, "logger", message, null, "main");
    }

    private static final class Recording implements LogHandler {
        final List<String> messages = new ArrayList<>();
        int flushes;
        int closes;

        @Override
        public void publish(LogEvent event) {
            messages.add(event.message());
        }

        @Override
        public void flush() {
            flushes++;
        }

        @Override
        public void close() {
            closes++;
        }
    }
}
