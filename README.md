# MyLogger

A modular Java logging library built around immutable log events, pluggable handlers, and interchangeable synchronous and asynchronous dispatch pipelines.

MyLogger separates the logging API from event processing, formatting, and output. Applications can send the same event stream to console, files, rolling files, or custom destinations, while controlling thresholds, context, and handler registration at runtime.

> **Status: 0.3.0-SNAPSHOT**
>
> The core logging API, synchronous and asynchronous pipelines, built-in handlers and formatters, runtime controls, and SLF4J 2.x integration are implemented. The project is still pre-1.0: APIs may change, and it should be evaluated against your application's reliability and performance requirements before production adoption.

## Features

- **Severity levels:** TRACE, DEBUG, INFO, WARN, ERROR, and OFF.
- **Immutable events:** timestamped events carry logger, thread, message, throwable, MDC context, and marker information.
- **Pluggable output:** handler and formatter SPIs keep destinations separate from the logging API.
- **Built-in handlers:** console, file, and size-based rolling-file output.
- **Synchronous and asynchronous dispatch:** bounded asynchronous queue with BLOCK and DROP overflow policies.
- **Lifecycle controls:** flush, close, queue draining, and an optional JVM shutdown hook.
- **Runtime management:** register/remove handlers and change the logging threshold.
- **Named loggers and filtering:** share a pipeline across logger names and apply per-handler level filters.
- **Efficient message creation:** parameterized messages and lazy `Supplier<String>` messages.
- **Diagnostic context:** thread-local MDC and markers are captured with each event.
- **Formatting:** human-readable output and JSON Lines.
- **Rate limiting:** limit the rate of events sent through a handler.
- **SLF4J 2.x integration:** route SLF4J calls through MyLogger.

## Requirements

- JDK 21 or newer
- Apache Maven

## Quick start

```bash
git clone https://github.com/mfalme1k0/MyLogger.git
cd MyLogger
mvn clean verify
```

The project currently builds as a Maven JAR. It is versioned `0.3.0-SNAPSHOT`; do not assume that this snapshot is available from Maven Central.

To install it into your local Maven repository:

```bash
mvn install
```

Then add:

```xml
<dependency>
    <groupId>com.mfalme1k0</groupId>
    <artifactId>custom-logger</artifactId>
    <version>0.3.0-SNAPSHOT</version>
</dependency>
```

## Usage

### Synchronous logging

```java
LogFormatter formatter = new DefaultLogFormatter();

LogHandler consoleHandler =
        new ConsoleLogHandler(formatter, System.out);

LogHandler fileHandler =
        new FileLogHandler(Path.of("logs/application.log"), formatter);

try (LoggerContext context = LoggerFactory.createContext(
        "application",
        LogLevel.INFO,
        List.of(consoleHandler, fileHandler)
)) {
    Logger logger = context.logger();

    MDC.put("requestId", "req-42");
    logger.info("user={} action={}", "ada", "login");
    logger.error("payment failed for order={}", orderId, exception);
    MDC.clear();

    context.flush();
}
```

### Asynchronous logging

```java
try (LoggerContext context = LoggerFactory.createAsyncContext(
        "application",
        LogLevel.DEBUG,
        List.of(consoleHandler, fileHandler),
        2048,
        OverflowPolicy.BLOCK
)) {
    Logger logger = context.logger();
    logger.debug("cache miss for key={}", key);
    context.flush();
}
```

The asynchronous pipeline uses a bounded queue. `BLOCK` applies backpressure when full; `DROP` discards events instead of waiting. Async logging is not durable message storage.

### JSON Lines

```java
LogHandler jsonFile = new FileLogHandler(
        Path.of("logs/application.jsonl"),
        new JsonLogFormatter()
);

Logger logger = LoggerFactory.create(
        "service",
        LogLevel.INFO,
        List.of(jsonFile)
);

logger.info("cache hit key={}", key);
```

### Runtime controls and named loggers

```java
try (LoggerContext context = LoggerFactory.createContext(
        "application", LogLevel.INFO, List.of(consoleHandler))) {

    context.setThreshold(LogLevel.DEBUG);
    context.addHandler(fileHandler);

    Logger db = context.getLogger("application.db");
    Logger http = context.getLogger("application.http");

    db.info("query took {}ms", 12);
    http.warn("slow response");

    db.info(() -> "plan=" + expensiveExplain());
}
```

### SLF4J 2.x

```java
LoggerContext context = LoggerFactory.createContext(
        "application",
        LogLevel.INFO,
        List.of(consoleHandler, fileHandler)
);

LoggingSystem.initialize(context);
context.registerShutdownHook();

org.slf4j.Logger log =
        org.slf4j.LoggerFactory.getLogger(MyService.class);

log.info("order {} paid", orderId);
```

SLF4J MDC is bridged to MyLogger's diagnostic context.

## Architecture

```text
Application
    |
    v
Logger API
    |
    v
Immutable LogEvent
    |
    v
Sync / Async Pipeline
    |
    +------> Console handler
    +------> File handler
    +------> Rolling file handler
    +------> Custom handlers
```

The handler and formatter extension points allow custom destinations and output formats without changing the core logging API.

## Building and testing

```bash
mvn clean verify
```

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Design decisions](docs/DESIGN-DECISIONS.md)
- [Roadmap](docs/ROADMAP.md)

## Current limitations

- The project is pre-1.0 and its public API may evolve.
- No database persistence handler is included.
- Async dispatch is in-process logging, not a durable queue or delivery guarantee.
- Benchmark results and performance claims are not published yet.

## License

MIT. See [LICENSE](LICENSE).