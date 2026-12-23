package com.mfalme1k0.logger.handlers.rate;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitHandlerTest {

    @Test
    void dropsEventsBeyondPermitsInWindow() {
        Recording delegate = new Recording();
        RateLimitHandler limited = new RateLimitHandler(delegate, 3);

        for (int i = 0; i < 10; i++) {
            limited.publish(event("m" + i));
        }

        assertEquals(3, delegate.messages.size());
        assertEquals(7, limited.droppedCount());
    }

    @Test
    void rejectsInvalidPermits() {
        assertThrows(IllegalArgumentException.class,
                () -> new RateLimitHandler(event -> {}, 0));
    }

    private static LogEvent event(String message) {
        return new LogEvent(Instant.now(), LogLevel.INFO, "logger", message, null, "main");
    }

    private static final class Recording implements LogHandler {
        final List<String> messages = new ArrayList<>();

        @Override
        public void publish(LogEvent event) {
            messages.add(event.message());
        }
    }
}
