package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RegistryAndSupplierTest {

    @Test
    void registryReturnsStableNamedLoggersSharingPipeline() {
        Recording handler = new Recording();
        LoggerContext ctx = LoggerFactory.createContext("root", LogLevel.INFO, List.of(handler));

        Logger a1 = ctx.getLogger("com.example.a");
        Logger a2 = ctx.getLogger("com.example.a");
        Logger b = ctx.getLogger("com.example.b");

        assertSame(a1, a2);
        assertNotSame(a1, b);

        a1.info("from-a");
        b.info("from-b");

        assertEquals(2, handler.events.size());
        assertEquals("com.example.a", handler.events.get(0).loggerName());
        assertEquals("com.example.b", handler.events.get(1).loggerName());
    }

    @Test
    void supplierIsNotInvokedWhenLevelDisabled() {
        Recording handler = new Recording();
        Logger logger = LoggerFactory.create("app", LogLevel.ERROR, List.of(handler));
        AtomicInteger calls = new AtomicInteger();

        logger.info(() -> {
            calls.incrementAndGet();
            return "expensive";
        });

        assertEquals(0, calls.get());
        assertTrue(handler.events.isEmpty());
    }

    @Test
    void supplierIsInvokedWhenLevelEnabled() {
        Recording handler = new Recording();
        Logger logger = LoggerFactory.create("app", LogLevel.INFO, List.of(handler));

        logger.info(() -> "lazy-hello");

        assertEquals(1, handler.events.size());
        assertEquals("lazy-hello", handler.events.get(0).message());
    }

    private static final class Recording implements LogHandler {
        final List<LogEvent> events = new ArrayList<>();

        @Override
        public void publish(LogEvent event) {
            events.add(event);
        }
    }
}
