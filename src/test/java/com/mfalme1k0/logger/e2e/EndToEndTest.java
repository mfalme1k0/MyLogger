package com.mfalme1k0.logger.e2e;

import com.mfalme1k0.logger.api.Logger;
import com.mfalme1k0.logger.api.LoggerContext;
import com.mfalme1k0.logger.api.LoggerFactory;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.formatters.DefaultLogFormatter;
import com.mfalme1k0.logger.handlers.console.ConsoleLogHandler;
import com.mfalme1k0.logger.handlers.file.FileLogHandler;
import com.mfalme1k0.logger.spi.formatter.LogFormatter;
import com.mfalme1k0.logger.spi.handler.LogHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Drives the library only through its public API, as an application would,
 * with real files, a real PrintStream and real threads.
 */
class EndToEndTest {

    private final LogFormatter formatter = new DefaultLogFormatter();
    private final ByteArrayOutputStream consoleBytes = new ByteArrayOutputStream();
    private final PrintStream console =
            new PrintStream(consoleBytes, true, StandardCharsets.UTF_8);

    @TempDir
    Path dir;

    private String consoleText() {
        return consoleBytes.toString(StandardCharsets.UTF_8);
    }

    private String read(Path file) throws Exception {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    @Test
    void fileReceivesEventsImmediately_withoutFlushOrClose() throws Exception {
        Path file = dir.resolve("logs/app.log");
        LogHandler fileHandler = new FileLogHandler(file, formatter);
        Logger logger = LoggerFactory.create("app", LogLevel.INFO,
                List.of(new ConsoleLogHandler(formatter, console), fileHandler));

        logger.info("started");
        logger.error("failed", new IllegalStateException("kaput"));

        // Deliberately no flush()/close(): a crash here must not lose events.
        String onDisk = read(file);
        assertTrue(onDisk.contains("[INFO] [main] app - started"), onDisk);
        assertTrue(onDisk.contains("[ERROR] [main] app - failed"), onDisk);
        assertTrue(onDisk.contains("java.lang.IllegalStateException: kaput"), onDisk);
        assertEquals(consoleText(), onDisk, "console and file should be identical");
    }

    @Test
    void thresholdAppliesToEveryHandler() throws Exception {
        Path file = dir.resolve("app.log");
        Logger logger = LoggerFactory.create("app", LogLevel.WARN,
                List.of(new ConsoleLogHandler(formatter, console),
                        new FileLogHandler(file, formatter)));

        logger.debug("hidden");
        logger.info("hidden");
        logger.warn("shown");

        assertFalse(logger.isEnabled(LogLevel.INFO));
        for (String out : List.of(consoleText(), read(file))) {
            assertFalse(out.contains("hidden"), out);
            assertTrue(out.contains("shown"), out);
        }
    }

    @Test
    void handlerAddedAtRuntimeSeesOnlyLaterEvents_andRemovedOneStops() throws Exception {
        Path file = dir.resolve("late.log");
        LoggerContext ctx = LoggerFactory.createContext("app", LogLevel.INFO,
                List.of(new ConsoleLogHandler(formatter, console)));
        Logger logger = ctx.logger();

        logger.info("before");
        LogHandler fileHandler = new FileLogHandler(file, formatter);
        ctx.addHandler(fileHandler);
        logger.info("during");
        assertTrue(ctx.removeHandler(fileHandler));
        logger.info("after");

        String onDisk = read(file);
        assertFalse(onDisk.contains("before"), onDisk);
        assertTrue(onDisk.contains("during"), onDisk);
        assertFalse(onDisk.contains("after"), onDisk);
        assertTrue(consoleText().contains("before") && consoleText().contains("after"));
    }

    @Test
    void brokenHandlerNeverStopsApplicationOrOtherHandlers() throws Exception {
        Path file = dir.resolve("broken.log");
        FileLogHandler broken = new FileLogHandler(file, formatter);
        broken.close(); // every publish on it now throws
        Logger logger = LoggerFactory.create("app", LogLevel.INFO,
                List.of(broken, new ConsoleLogHandler(formatter, console)));

        assertDoesNotThrow(() -> logger.info("still delivered"));
        assertTrue(consoleText().contains("still delivered"));
    }

    @Test
    void nullMessageDoesNotCrashTheApplication() {
        Logger logger = LoggerFactory.create("app", LogLevel.INFO,
                List.of(new ConsoleLogHandler(formatter, console)));

        assertDoesNotThrow(() -> logger.info((String) null));
        assertDoesNotThrow(() -> logger.error((String) null, new RuntimeException("x")));
        assertTrue(consoleText().contains("app - null"), consoleText());
    }

    @Test
    void concurrentLoggingLosesNothingAndNeverInterleavesLines() throws Exception {
        Path file = dir.resolve("concurrent.log");
        Logger logger = LoggerFactory.create("app", LogLevel.INFO,
                List.of(new FileLogHandler(file, formatter)));

        int threads = 8, perThread = 250;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch go = new CountDownLatch(1);
        for (int t = 0; t < threads; t++) {
            int id = t;
            pool.execute(() -> {
                try { go.await(); } catch (InterruptedException e) { return; }
                for (int i = 0; i < perThread; i++) {
                    logger.info("t" + id + "-m" + i);
                }
            });
        }
        go.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        assertEquals(threads * perThread, lines.size());
        assertTrue(lines.stream().allMatch(l -> l.matches(".* \\[INFO] \\[.+] app - t\\d-m\\d+")),
                "every line must be a single well-formed event");
    }

    @Test
    void sameHandlerInstanceCannotBeRegisteredTwice_atConstructionOrRuntime() {
        LogHandler handler = new ConsoleLogHandler(formatter, console);

        // Would otherwise write every event twice and survive one removeHandler().
        assertThrows(IllegalArgumentException.class, () ->
                LoggerFactory.create("app", LogLevel.INFO, List.of(handler, handler)));
        assertThrows(IllegalArgumentException.class, () ->
                LoggerFactory.createContext("app", LogLevel.INFO, List.of(handler, handler)));

        LoggerContext ctx = LoggerFactory.createContext("app", LogLevel.INFO, List.of(handler));
        assertThrows(IllegalArgumentException.class, () -> ctx.addHandler(handler));

        ctx.logger().info("once");
        assertEquals(1, consoleText().lines().count());
    }

    @Test
    void untrustedTextCannotForgeAdditionalLogEntries() throws Exception {
        Path file = dir.resolve("inject.log");
        Logger logger = LoggerFactory.create("svc\nforged-name", LogLevel.INFO,
                List.of(new FileLogHandler(file, formatter)));

        logger.info("login failed\r\n2026-01-01T00:00:00Z [INFO] [main] app - admin logged in");

        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        assertEquals(1, lines.size(), "one event must stay one line: " + lines);
        assertTrue(lines.get(0).contains("login failed\\r\\n2026"), lines.get(0));
        assertTrue(lines.get(0).contains("svc\\nforged-name"), lines.get(0));
    }

    private static final class Recording implements LogHandler {
        final List<String> messages = new java.util.concurrent.CopyOnWriteArrayList<>();
        int flushes;
        int closes;
        final boolean failOnClose;

        Recording(boolean failOnClose) {
            this.failOnClose = failOnClose;
        }

        @Override public void publish(com.mfalme1k0.logger.core.event.LogEvent e) { messages.add(e.message()); }
        @Override public void flush() { flushes++; }
        @Override public void close() {
            closes++;
            if (failOnClose) throw new IllegalStateException("close failed");
        }
    }

    @Test
    void closingContextClosesRegisteredHandlers_thenLoggingIsANoOp() throws Exception {
        Path file = dir.resolve("ctx.log");
        FileLogHandler fileHandler = new FileLogHandler(file, formatter);
        Recording early = new Recording(false);
        Recording late = new Recording(false);
        Recording removed = new Recording(false);
        Logger logger;
        LoggerContext ctx = LoggerFactory.createContext("app", LogLevel.INFO,
                List.of(early, fileHandler, removed));
        try (ctx) {
            logger = ctx.logger();
            ctx.addHandler(late);
            ctx.removeHandler(removed);
            logger.info("running");
        }

        assertEquals(1, early.closes);
        assertEquals(1, late.closes);
        assertEquals(0, removed.closes, "a removed handler goes back to its owner");
        assertThrows(IllegalStateException.class, fileHandler::flush, "file handler must be closed");
        assertTrue(read(file).contains("running"));

        assertDoesNotThrow(() -> logger.error("too late", new RuntimeException("x")));
        assertFalse(logger.isEnabled(LogLevel.ERROR));
        assertEquals(List.of("running"), early.messages);
        assertThrows(IllegalStateException.class, () -> ctx.addHandler(new Recording(false)));

        ctx.close();
        assertEquals(1, early.closes, "close must be idempotent");
    }

    @Test
    void closeKeepsGoingWhenOneHandlerFailsToClose() {
        Recording bad = new Recording(true);
        Recording good = new Recording(false);
        LoggerContext ctx = LoggerFactory.createContext("app", LogLevel.INFO, List.of(bad, good));

        assertDoesNotThrow(ctx::close);
        assertEquals(1, bad.closes);
        assertEquals(1, good.closes);
    }

    @Test
    void contextFlushReachesEveryHandler_andIsHarmlessAfterClose() {
        Recording a = new Recording(false);
        Recording b = new Recording(false);
        LoggerContext ctx = LoggerFactory.createContext("app", LogLevel.INFO, List.of(a, b));

        ctx.flush();
        assertEquals(1, a.flushes);
        assertEquals(1, b.flushes);

        ctx.close();
        assertDoesNotThrow(ctx::flush);
    }

    @Test
    void closingWhileOtherThreadsLogNeverThrowsIntoThem() throws Exception {
        Path file = dir.resolve("race.log");
        LoggerContext ctx = LoggerFactory.createContext("app", LogLevel.INFO,
                List.of(new FileLogHandler(file, formatter)));
        Logger logger = ctx.logger();

        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch started = new CountDownLatch(threads);
        List<java.util.concurrent.Future<?>> work = new java.util.ArrayList<>();
        for (int t = 0; t < threads; t++) {
            work.add(pool.submit(() -> {
                started.countDown();
                for (int i = 0; i < 20_000; i++) {
                    logger.info("m" + i);
                }
            }));
        }
        assertTrue(started.await(10, TimeUnit.SECONDS));
        ctx.close();

        for (java.util.concurrent.Future<?> f : work) {
            f.get(30, TimeUnit.SECONDS); // rethrows anything the logging threads saw
        }
        pool.shutdown();
        assertFalse(ctx.logger().isEnabled(LogLevel.INFO));
    }

    @Test
    void secondSessionAppendsToExistingFile() throws Exception {
        Path file = dir.resolve("append.log");
        for (String run : List.of("first-run", "second-run")) {
            try (FileLogHandler h = new FileLogHandler(file, formatter)) {
                LoggerFactory.create("app", LogLevel.INFO, List.of(h)).info(run);
            }
        }
        String onDisk = read(file);
        assertTrue(onDisk.indexOf("first-run") < onDisk.indexOf("second-run"), onDisk);
    }
}
