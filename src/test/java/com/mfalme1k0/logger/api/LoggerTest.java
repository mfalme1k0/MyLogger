package com.mfalme1k0.logger.api;

import com.mfalme1k0.logger.core.event.LogEvent;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.pipeline.SynchronousLogPipeline;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggerTest {

    private static final String NAME = "com.example.Application";

    @Test
    void isEnabledReturnsTrueForLevelsAtOrAboveThreshold() {
        DefaultLogger logger = loggerWith(LogLevel.INFO);

        assertTrue(logger.isEnabled(LogLevel.INFO));
        assertTrue(logger.isEnabled(LogLevel.WARN));
        assertTrue(logger.isEnabled(LogLevel.ERROR));
    }

    @Test
    void isEnabledReturnsFalseForLevelsBelowThreshold() {
        DefaultLogger logger = loggerWith(LogLevel.INFO);

        assertFalse(logger.isEnabled(LogLevel.TRACE));
        assertFalse(logger.isEnabled(LogLevel.DEBUG));
    }

    @Test
    void isEnabledReturnsFalseForEveryEventLevelWhenThresholdIsOff() {
        DefaultLogger logger = loggerWith(LogLevel.OFF);

        assertFalse(logger.isEnabled(LogLevel.TRACE));
        assertFalse(logger.isEnabled(LogLevel.DEBUG));
        assertFalse(logger.isEnabled(LogLevel.INFO));
        assertFalse(logger.isEnabled(LogLevel.WARN));
        assertFalse(logger.isEnabled(LogLevel.ERROR));
    }

    @Test
    void isEnabledReturnsTrueForEveryEventLevelWhenThresholdIsTrace() {
        DefaultLogger logger = loggerWith(LogLevel.TRACE);

        assertTrue(logger.isEnabled(LogLevel.TRACE));
        assertTrue(logger.isEnabled(LogLevel.DEBUG));
        assertTrue(logger.isEnabled(LogLevel.INFO));
        assertTrue(logger.isEnabled(LogLevel.WARN));
        assertTrue(logger.isEnabled(LogLevel.ERROR));
    }

    @Test
    void guardPreventsDisabledLevelsFromReachingHandlers() {
        List<LogEvent> received = new ArrayList<>();
        LogHandler handler = received::add;

        DefaultLogger logger = new DefaultLogger(
                NAME,
                new SynchronousLogPipeline(LogLevel.INFO, List.of(handler))
        );

        logger.trace("dropped");
        logger.debug("dropped");
        logger.info("kept");
        logger.error("kept");

        assertEquals(2, received.size());
        assertEquals(LogLevel.INFO, received.get(0).level());
        assertEquals(LogLevel.ERROR, received.get(1).level());
    }

    private DefaultLogger loggerWith(LogLevel threshold) {
        return new DefaultLogger(
                NAME,
                new SynchronousLogPipeline(threshold, List.of())
        );
    }
}