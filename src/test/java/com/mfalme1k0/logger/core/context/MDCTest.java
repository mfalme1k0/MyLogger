package com.mfalme1k0.logger.core.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class MDCTest {

    @AfterEach
    void clearContext() {
        MDC.clear();
    }

    @Test
    void putGetRemoveAndClear() {
        MDC.put("requestId", "r-1");
        assertEquals("r-1", MDC.get("requestId"));
        MDC.remove("requestId");
        assertNull(MDC.get("requestId"));
        MDC.put("a", "1");
        MDC.put("b", "2");
        MDC.clear();
        assertTrue(MDC.getCopyOfContextMap().isEmpty());
    }

    @Test
    void nullValueRemovesKey() {
        MDC.put("k", "v");
        MDC.put("k", null);
        assertNull(MDC.get("k"));
    }

    @Test
    void snapshotIsImmutableAndIndependent() {
        MDC.put("k", "v");
        Map<String, String> snap = MDC.getCopyOfContextMap();
        MDC.put("k", "changed");
        assertEquals("v", snap.get("k"));
        assertThrows(UnsupportedOperationException.class, () -> snap.put("x", "y"));
    }

    @Test
    void contextIsThreadLocal() throws Exception {
        MDC.put("k", "main");
        AtomicReference<String> other = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Thread t = new Thread(() -> {
            other.set(MDC.get("k"));
            MDC.put("k", "worker");
            done.countDown();
        });
        t.start();
        done.await();
        t.join();
        assertNull(other.get());
        assertEquals("main", MDC.get("k"));
    }

    @Test
    void rejectsBlankKey() {
        assertThrows(IllegalArgumentException.class, () -> MDC.put("  ", "v"));
        assertThrows(NullPointerException.class, () -> MDC.put(null, "v"));
    }
}
