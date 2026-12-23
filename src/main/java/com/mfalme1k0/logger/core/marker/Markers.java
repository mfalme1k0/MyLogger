package com.mfalme1k0.logger.core.marker;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Thread-local log markers. Snapshotted onto each {@code LogEvent} at
 * publication time, similar to MDC.
 */
public final class Markers {

    private static final ThreadLocal<Set<String>> CURRENT =
            ThreadLocal.withInitial(LinkedHashSet::new);

    private Markers() {
    }

    public static void add(String marker) {
        Objects.requireNonNull(marker, "marker");
        if (marker.isBlank()) {
            throw new IllegalArgumentException("marker must not be blank");
        }
        CURRENT.get().add(marker);
    }

    public static void remove(String marker) {
        Objects.requireNonNull(marker, "marker");
        CURRENT.get().remove(marker);
    }

    public static void clear() {
        CURRENT.get().clear();
    }

    public static boolean contains(String marker) {
        Objects.requireNonNull(marker, "marker");
        return CURRENT.get().contains(marker);
    }

    /**
     * Immutable snapshot of markers on the current thread.
     */
    public static Set<String> getCopy() {
        Set<String> live = CURRENT.get();
        if (live.isEmpty()) {
            return Set.of();
        }
        return Set.copyOf(live);
    }
}
