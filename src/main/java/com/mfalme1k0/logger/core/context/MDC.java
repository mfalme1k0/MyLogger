package com.mfalme1k0.logger.core.context;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Thread-local mapped diagnostic context. Values put on the current thread
 * are snapshotted into each {@link com.mfalme1k0.logger.core.event.LogEvent}
 * at publication time.
 *
 * <p>Callers should clear context at task boundaries so values do not leak
 * across thread-pool work items. Use {@link #clear()} or {@link #remove(String)}.
 */
public final class MDC {

    private static final ThreadLocal<Map<String, String>> CONTEXT =
            ThreadLocal.withInitial(HashMap::new);

    private MDC() {
    }

    public static void put(String key, String value) {
        Objects.requireNonNull(key, "key");
        if (key.isBlank()) {
            throw new IllegalArgumentException("key must not be blank");
        }
        if (value == null) {
            remove(key);
            return;
        }
        CONTEXT.get().put(key, value);
    }

    public static String get(String key) {
        Objects.requireNonNull(key, "key");
        return CONTEXT.get().get(key);
    }

    public static void remove(String key) {
        Objects.requireNonNull(key, "key");
        CONTEXT.get().remove(key);
    }

    public static void clear() {
        CONTEXT.get().clear();
    }

    /**
     * Returns an immutable snapshot of the current thread's context map.
     */
    public static Map<String, String> getCopyOfContextMap() {
        Map<String, String> current = CONTEXT.get();
        if (current.isEmpty()) {
            return Map.of();
        }
        return Map.copyOf(current);
    }

    /**
     * Replaces the current thread's context with a copy of {@code context}.
     * Pass {@code null} or an empty map to clear.
     */
    public static void setContextMap(Map<String, String> context) {
        Map<String, String> local = CONTEXT.get();
        local.clear();
        if (context != null && !context.isEmpty()) {
            for (Map.Entry<String, String> entry : context.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    local.put(entry.getKey(), entry.getValue());
                }
            }
        }
    }
}
