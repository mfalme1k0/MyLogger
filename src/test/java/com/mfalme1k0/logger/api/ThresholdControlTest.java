package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ThresholdControlTest {

    @Test
    void setThresholdAffectsSubsequentEvents() {
        Recording handler = new Recording();
        LoggerContext ctx = LoggerFactory.createContext(
                "app", LogLevel.INFO, List.of(handler));
        Logger logger = ctx.logger();

        logger.debug("hidden");
        assertTrue(handler.messages.isEmpty());

        ctx.setThreshold(LogLevel.DEBUG);
        assertEquals(LogLevel.DEBUG, ctx.getThreshold());
        logger.debug("visible");
        assertEquals(List.of("visible"), handler.messages);

        ctx.setThreshold(LogLevel.ERROR);
        logger.info("hidden-again");
        assertEquals(List.of("visible"), handler.messages);

        ctx.close();
        assertThrows(IllegalStateException.class, () -> ctx.setThreshold(LogLevel.INFO));
    }

    private static final class Recording implements LogHandler {
        final List<String> messages = new ArrayList<>();

        @Override
        public void publish(LogEvent event) {
            messages.add(event.message());
        }
    }
}
