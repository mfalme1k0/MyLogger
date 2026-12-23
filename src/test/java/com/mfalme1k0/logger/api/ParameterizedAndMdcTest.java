package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.context.MDC;
import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.pipeline.SynchronousLogPipeline;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ParameterizedAndMdcTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void parameterizedMessageIsFormattedBeforePublish() {
        Recording handler = new Recording();
        Logger logger = new DefaultLogger("app",
                new SynchronousLogPipeline(LogLevel.INFO, List.of(handler)));

        logger.info("user={} action={}", "ada", "login");

        assertEquals(1, handler.events.size());
        assertEquals("user=ada action=login", handler.events.get(0).message());
    }

    @Test
    void lastThrowableArgumentIsDetachedFromPatternArgs() {
        Recording handler = new Recording();
        Logger logger = new DefaultLogger("app",
                new SynchronousLogPipeline(LogLevel.INFO, List.of(handler)));
        RuntimeException boom = new RuntimeException("x");

        logger.error("failed for user={}", "ada", boom);

        LogEvent event = handler.events.get(0);
        assertEquals("failed for user=ada", event.message());
        assertSame(boom, event.throwable());
    }

    @Test
    void mdcSnapshotIsCapturedOnEvent() {
        Recording handler = new Recording();
        Logger logger = new DefaultLogger("app",
                new SynchronousLogPipeline(LogLevel.INFO, List.of(handler)));

        MDC.put("requestId", "r-9");
        logger.info("handled");
        MDC.clear();

        assertEquals("r-9", handler.events.get(0).context().get("requestId"));
        assertTrue(MDC.getCopyOfContextMap().isEmpty());
    }

    @Test
    void disabledLevelSkipsFormattingWork() {
        Recording handler = new Recording();
        Logger logger = new DefaultLogger("app",
                new SynchronousLogPipeline(LogLevel.ERROR, List.of(handler)));

        logger.info("user={}", new Object() {
            @Override
            public String toString() {
                fail("toString should not run when level disabled");
                return "x";
            }
        });

        assertTrue(handler.events.isEmpty());
    }

    private static final class Recording implements LogHandler {
        final List<LogEvent> events = new ArrayList<>();

        @Override
        public void publish(LogEvent event) {
            events.add(event);
        }
    }
}
