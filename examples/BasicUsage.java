import com.mfalme1k0.logger.api.Logger;
import com.mfalme1k0.logger.api.LoggerContext;
import com.mfalme1k0.logger.api.LoggerFactory;
import com.mfalme1k0.logger.core.context.MDC;
import com.mfalme1k0.logger.core.level.LogLevel;
import com.mfalme1k0.logger.core.pipeline.OverflowPolicy;
import com.mfalme1k0.logger.formatters.DefaultLogFormatter;
import com.mfalme1k0.logger.formatters.JsonLogFormatter;
import com.mfalme1k0.logger.handlers.console.ConsoleLogHandler;
import com.mfalme1k0.logger.handlers.file.FileLogHandler;
import com.mfalme1k0.logger.handlers.file.RollingFileLogHandler;
import com.mfalme1k0.logger.spi.formatter.LogFormatter;
import com.mfalme1k0.logger.spi.handler.LogHandler;

import java.nio.file.Path;
import java.util.List;

/**
 * Illustrative usage of the public API. Not executed by the test suite.
 * Compile against the packaged JAR to try it locally.
 */
public final class BasicUsage {

    public static void main(String[] args) throws Exception {
        LogFormatter text = new DefaultLogFormatter();
        LogFormatter json = new JsonLogFormatter();

        LogHandler console = new ConsoleLogHandler(text, System.out);
        LogHandler file = new FileLogHandler(Path.of("logs/app.log"), text);
        LogHandler rolling = new RollingFileLogHandler(
                Path.of("logs/roll.log"), json, 1_000_000);

        try (LoggerContext context = LoggerFactory.createContext(
                "demo",
                LogLevel.INFO,
                List.of(console, file)
        )) {
            context.addHandler(rolling);
            context.setThreshold(LogLevel.DEBUG);

            Logger logger = context.logger();
            MDC.put("requestId", "req-1");
            logger.debug("starting");
            logger.info("user={} action={}", "ada", "login");
            try {
                throw new IllegalStateException("demo failure");
            } catch (RuntimeException ex) {
                logger.error("operation failed for user={}", "ada", ex);
            }
            MDC.clear();
            context.flush();
        }

        // Async path
        try (LoggerContext async = LoggerFactory.createAsyncContext(
                "async-demo",
                LogLevel.INFO,
                List.of(new ConsoleLogHandler(text, System.out)),
                256,
                OverflowPolicy.DROP
        )) {
            async.logger().info("async event={}", 42);
            async.flush();
        }
    }

    private BasicUsage() {
    }
}
