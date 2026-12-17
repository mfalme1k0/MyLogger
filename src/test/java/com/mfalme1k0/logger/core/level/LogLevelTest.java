
package com.mfalme1k0.logger.core.level;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class LogLevelTest {

    @Test
    void shouldDefineAllSupportedLevels() {
        assertArrayEquals(
                new LogLevel[]{
                        LogLevel.TRACE,
                        LogLevel.DEBUG,
                        LogLevel.INFO,
                        LogLevel.WARN,
                        LogLevel.ERROR,
                        LogLevel.OFF
                },
                LogLevel.values()
        );
    }

    @Test
    void shouldExposeExplicitSeverityValues() {
        assertEquals(0, LogLevel.TRACE.severity());
        assertEquals(1, LogLevel.DEBUG.severity());
        assertEquals(2, LogLevel.INFO.severity());
        assertEquals(3, LogLevel.WARN.severity());
        assertEquals(4, LogLevel.ERROR.severity());
        assertEquals(5, LogLevel.OFF.severity());
    }

    @Test
    void shouldAcceptEventsAtOrAboveConfiguredThreshold() {
        assertTrue(LogLevel.INFO.allows(LogLevel.INFO));
        assertTrue(LogLevel.INFO.allows(LogLevel.WARN));
        assertTrue(LogLevel.INFO.allows(LogLevel.ERROR));
    }

    @Test
    void shouldRejectEventsBelowConfiguredThreshold() {
        assertFalse(LogLevel.INFO.allows(LogLevel.TRACE));
        assertFalse(LogLevel.INFO.allows(LogLevel.DEBUG));
    }

    @Test
    void offShouldRejectAllEvents() {
        for (LogLevel eventLevel : LogLevel.values()) {
            assertFalse(LogLevel.OFF.allows(eventLevel));
        }
    }

    @Test
    void offShouldNeverBeAcceptedAsAnEvent() {
        for (LogLevel threshold : LogLevel.values()) {
            assertFalse(threshold.allows(LogLevel.OFF));
        }
    }

    @Test
    void shouldRejectNullEventLevel() {
        assertThrows(
                NullPointerException.class,
                () -> LogLevel.INFO.allows(null)
        );
    }

    @Test
    void shouldHaveUniqueSeverityValues() {
        long distinctSeverities = Arrays.stream(LogLevel.values())
                .map(LogLevel::severity)
                .distinct()
                .count();

        assertEquals(LogLevel.values().length, distinctSeverities);
    }
}
