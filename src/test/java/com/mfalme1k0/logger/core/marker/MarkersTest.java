package com.mfalme1k0.logger.core.marker;

import com.mfalme1k0.logger.api.Logger;
import com.mfalme1k0.logger.api.LoggerFactory;
import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MarkersTest {

    @AfterEach
    void clear() {
        Markers.clear();
    }

    @Test
    void snapshotCopiedOntoEvents() {
        Recording handler = new Recording();
        Logger logger = LoggerFactory.create("app", LogLevel.INFO, List.of(handler));

        Markers.add("AUDIT");
        Markers.add("SECURITY");
        logger.info("checked");
        Markers.clear();

        assertEquals(Set.of("AUDIT", "SECURITY"), handler.events.get(0).markers());
    }

    @Test
    void rejectsBlankMarker() {
        assertThrows(IllegalArgumentException.class, () -> Markers.add("  "));
    }

    private static final class Recording implements LogHandler {
        final List<LogEvent> events = new ArrayList<>();

        @Override
        public void publish(LogEvent event) {
            events.add(event);
        }
    }
}
