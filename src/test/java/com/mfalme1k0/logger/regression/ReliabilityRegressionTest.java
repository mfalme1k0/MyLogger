package com.mfalme1k0.logger.regression;

import com.mfalme1k0.logger.api.Logger;
import com.mfalme1k0.logger.api.LoggerContext;
import com.mfalme1k0.logger.api.LoggerFactory;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.pipeline.OverflowPolicy;
import com.mfalme1k0.logger.formatters.DefaultLogFormatter;
import com.mfalme1k0.logger.handlers.file.FileLogHandler;
import com.mfalme1k0.logger.handlers.file.RollingFileLogHandler;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ReliabilityRegressionTest {

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private static LoggerContext async(int capacity, LogHandler handler) {
        return LoggerFactory.createAsyncContext(
                "test", LogLevel.INFO, List.of(handler), capacity, OverflowPolicy.BLOCK);
    }

    @Test
    void errorInHandlerDoesNotKillWorker() {
        List<String> seen = new CopyOnWriteArrayList<>();
        try (LoggerContext context = async(2, event -> {
            seen.add(event.message());
            throw new AssertionError("boom");
        })) {
            for (int i = 0; i < 10; i++) {
                context.logger().info("m");
            }
        }
        assertEquals(10, seen.size());
    }

    @Test
    void handlerThatLogsDoesNotDeadlock() {
        AtomicReference<Logger> logger = new AtomicReference<>();
        try (LoggerContext context = async(1, event -> {
            if (event.message().equals("outer")) {
                pause(20);
                logger.get().info("inner");
            }
        })) {
            logger.set(context.logger());
            for (int i = 0; i < 5; i++) {
                context.logger().info("outer");
            }
        }
    }

    @Test
    void flushWaitsForTheEventBeingHandled() {
        List<String> seen = new CopyOnWriteArrayList<>();
        try (LoggerContext context = async(8, event -> {
            pause(200);
            seen.add(event.message());
        })) {
            context.logger().info("a");
            pause(50);
            context.flush();
            assertEquals(1, seen.size());
        }
    }

    @Test
    void interruptedCallerStillLogsAndCloseStillDrains() {
        List<String> seen = new CopyOnWriteArrayList<>();
        LoggerContext context = async(64, event -> {
            pause(5);
            seen.add(event.message());
        });
        Thread.currentThread().interrupt();
        for (int i = 0; i < 50; i++) {
            context.logger().info("m");
        }
        context.close();
        assertTrue(Thread.interrupted(), "interrupt status must be preserved");
        assertEquals(50, seen.size());
    }

    @Test
    void unpairedSurrogateDoesNotBreakFileLogging(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("a.log");
        try (LoggerContext context = LoggerFactory.createContext("test", LogLevel.INFO,
                List.of(new FileLogHandler(file, new DefaultLogFormatter())))) {
            context.logger().info("bad \uD83D end");
            context.logger().info("after");
        }
        List<String> lines = Files.readAllLines(file);
        assertEquals(2, lines.size());
        assertTrue(lines.get(1).endsWith("after"));
    }

    @Test
    void rollingSurvivesExternalDeletion(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("a.log");
        try (LoggerContext context = LoggerFactory.createContext("test", LogLevel.INFO,
                List.of(new RollingFileLogHandler(file, new DefaultLogFormatter(), 10)))) {
            context.logger().info("first");
            Files.delete(file);
            context.logger().info("second");
        }
        assertTrue(Files.readString(file).contains("second"));
    }
}
