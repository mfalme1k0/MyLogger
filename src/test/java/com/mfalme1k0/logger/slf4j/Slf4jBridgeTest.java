package com.mfalme1k0.logger.slf4j;

import com.mfalme1k0.logger.api.LoggerContext;
import com.mfalme1k0.logger.api.LoggingSystem;
import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.MDC;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Slf4jBridgeTest {

    private Recording handler;
    private LoggerContext context;

    @BeforeEach
    void setUp() {
        LoggingSystem.reset();
        handler = new Recording();
        context = com.mfalme1k0.logger.api.LoggerFactory.createContext(
                "root", LogLevel.DEBUG, List.of(handler));
        LoggingSystem.initialize(context);
    }

    @AfterEach
    void tearDown() {
        context.close();
        LoggingSystem.reset();
        MDC.clear();
    }

    @Test
    void slf4jLoggerRoutesThroughMyLogger() {
        Logger log = org.slf4j.LoggerFactory.getLogger("com.example.Service");
        log.info("hello {}", "world");

        assertFalse(handler.events.isEmpty());
        LogEvent event = handler.events.get(handler.events.size() - 1);
        assertEquals("com.example.Service", event.loggerName());
        assertEquals("hello world", event.message());
        assertEquals(LogLevel.INFO, event.level());
    }

    @Test
    void mdcFlowsIntoEvents() {
        Logger log = org.slf4j.LoggerFactory.getLogger("mdc-test");
        MDC.put("requestId", "r-1");
        log.info("with-mdc");
        MDC.clear();

        LogEvent event = handler.events.get(handler.events.size() - 1);
        assertEquals("r-1", event.context().get("requestId"));
    }

    @Test
    void levelFilteringHonored() {
        context.setThreshold(LogLevel.ERROR);
        Logger log = org.slf4j.LoggerFactory.getLogger("quiet");
        int before = handler.events.size();
        log.info("should-not-appear");
        assertEquals(before, handler.events.size());
    }

    private static final class Recording implements LogHandler {
        final List<LogEvent> events = new ArrayList<>();

        @Override
        public void publish(LogEvent event) {
            events.add(event);
        }
    }
}
