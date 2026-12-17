
package com.mfalme1k0.logger.spi.handler;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class LogHandlerContractTest {

    @Test
    void shouldAllowFlushWithoutRequiringAnImplementation() {
        LogHandler handler = new TestHandler();

        assertDoesNotThrow(handler::flush);
    }

    @Test
    void shouldAllowCloseWithoutRequiringAnImplementation() {
        LogHandler handler = new TestHandler();

        assertDoesNotThrow(handler::close);
    }

    @Test
    void defaultCloseShouldFlush() {
        TestHandler handler = new TestHandler();

        handler.close();

        assertEquals(1, handler.flushCount);
    }

    private static final class TestHandler implements LogHandler {

        private int flushCount;

        @Override
        public void publish(LogEvent event) {
            // No-op test implementation.
        }

        @Override
        public void flush() {
            flushCount++;
        }
    }
}
