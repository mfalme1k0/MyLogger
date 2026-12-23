# MyLogger

A lightweight, extensible Java logging library built around immutable log
events, a small public API, and pluggable output handlers.

The library separates logging API usage, event processing, formatting and
output destinations. It supports both synchronous and asynchronous dispatch
to multiple handlers, runtime handler registration, coordinated lifecycle
management, parameterized messages, mapped diagnostic context (MDC), and
optional JSON formatting.

> **Development status:** Core synchronous and asynchronous pipelines,
> public API, logger factory, built-in console and file handlers, runtime
> handler registration, lifecycle management, parameterized logging, MDC,
> and JSON formatting are implemented and tested. Suitable for evaluation
> and non-critical workloads. API may still evolve before a 1.0 release.

## Project goals

* Provide a simple logging API for Java applications.
* Support TRACE, DEBUG, INFO, WARN and ERROR severity levels.
* Separate event creation, filtering, formatting and output.
* Support multiple output destinations through pluggable handlers.
* Provide built-in console and file handlers.
* Allow applications to register and remove handlers at runtime.
* Support custom handlers and formatters.
* Support asynchronous logging with bounded queuing and explicit overflow policy.
* Support parameterized messages and diagnostic context (MDC).
* Keep optional persistence integrations separate from the core.

## Technology

| Component     | Technology          |
|---------------|---------------------|
| Language      | Java 21             |
| Build system  | Apache Maven        |
| Testing       | JUnit Jupiter 5     |
| Packaging     | Maven JAR           |

## Current implementation

| Component                              | Status      |
|----------------------------------------|-------------|
| LogLevel                               | Implemented |
| LogEvent (+ MDC context)               | Implemented |
| LogHandler SPI                         | Implemented |
| LogFormatter SPI                       | Implemented |
| DefaultLogFormatter                    | Implemented |
| JsonLogFormatter                       | Implemented |
| ConsoleLogHandler                      | Implemented |
| FileLogHandler                         | Implemented |
| Public Logger API                      | Implemented |
| Parameterized `{}` messages            | Implemented |
| MDC (thread-local context)             | Implemented |
| DefaultLogger                          | Implemented |
| LoggerFactory (sync + async)           | Implemented |
| LoggerContext (flush / close)          | Implemented |
| LogPipeline abstraction                | Implemented |
| SynchronousLogPipeline                 | Implemented |
| AsyncLogPipeline                       | Implemented |
| OverflowPolicy (BLOCK / DROP)          | Implemented |
| Runtime handler registration/removal   | Implemented |
| Coordinated lifecycle management       | Implemented |
| Runtime threshold changes               | Implemented |
| RollingFileLogHandler                    | Implemented |
| LevelFilterHandler                       | Implemented |
| Named LoggerRegistry                     | Implemented |
| Lazy Supplier messages                   | Implemented |
| Markers (thread-local)                   | Implemented |
| RateLimitHandler                         | Implemented |
| Injectable Clock                         | Implemented |
| JVM shutdown hook helper                 | Implemented |
| LoggingSystem bootstrap                  | Implemented |
| SLF4J 2.x bridge                         | Implemented |
| Database persistence handler           | Not started |

## Basic usage (synchronous)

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

## JSON / structured output

```java
LogHandler jsonFile = new FileLogHandler(
        Path.of("logs/app.jsonl"),
        new JsonLogFormatter()
);

Logger logger = LoggerFactory.create("service", LogLevel.INFO, List.of(jsonFile));
logger.info("cache hit key={}", key);
```

## Asynchronous usage

```java
LoggerContext context = LoggerFactory.createAsyncContext(
        "application",
        LogLevel.DEBUG,
        List.of(consoleHandler, fileHandler),
        2048,
        OverflowPolicy.BLOCK
);

Logger logger = context.logger();
logger.debug("cache miss for key={}", key);
context.flush();
context.close();
```


## Runtime threshold and rolling files

```java
LoggerContext context = LoggerFactory.createContext(
        "application", LogLevel.INFO, List.of(consoleHandler));

context.setThreshold(LogLevel.DEBUG); // hot-change verbosity

LogHandler rolling = new RollingFileLogHandler(
        Path.of("logs/app.log"),
        new DefaultLogFormatter(),
        5_000_000 // roll after ~5 MiB
);
context.addHandler(rolling);
```


## Named loggers and per-handler filters

```java
try (LoggerContext context = LoggerFactory.createContext(
        "application", LogLevel.DEBUG, List.of(
                new LevelFilterHandler(consoleHandler, LogLevel.WARN),
                fileHandler
        ))) {
    Logger db = context.getLogger("app.db");
    Logger http = context.getLogger("app.http");
    db.info("query took {}ms", 12);
    http.warn("slow response");

    // Lazy: supplier runs only if INFO is enabled
    db.info(() -> "plan=" + expensiveExplain());
}
```


## Markers, rate limits, shutdown

```java
Markers.add("AUDIT");
logger.info("sensitive operation");
Markers.clear();

LogHandler limited = new RateLimitHandler(consoleHandler, 100); // max 100/sec

context.registerShutdownHook(); // flush+close on JVM exit
```


## SLF4J integration

MyLogger registers as an SLF4J 2.x service provider. Initialize once at startup:

```java
LoggerContext context = com.mfalme1k0.logger.api.LoggerFactory.createContext(
        "root", LogLevel.INFO, List.of(consoleHandler, fileHandler));
LoggingSystem.initialize(context);
context.registerShutdownHook();

// Any library using SLF4J now routes here:
org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MyService.class);
log.info("order {} paid", orderId);
```

SLF4J MDC maps to MyLogger MDC. Add `slf4j-api` on the application classpath
(declared by this project as a dependency).

## Building and testing

```bash
mvn test
mvn package
```

Requires JDK 21+.

## Documentation

* [Architecture](docs/ARCHITECTURE.md)
* [Design decisions](docs/DESIGN-DECISIONS.md)
* [Roadmap](docs/ROADMAP.md)

## License

MIT — see [LICENSE](LICENSE).
