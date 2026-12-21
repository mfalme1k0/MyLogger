# MyLogger

A lightweight, extensible Java logging library built around immutable log
events, a small public API, and pluggable output handlers.

The library separates logging API usage, event processing, formatting and
output destinations. It supports synchronous logging to multiple handlers,
including runtime registration and removal of handlers.

> **Development status:** Early development. The synchronous logging
> foundation, public API, logger factory, built-in console and file handlers,
> runtime handler registration, and context flush and shutdown are
> implemented. Asynchronous dispatch remains planned. Not yet recommended
> for production use.

## Project goals

- Provide a simple logging API for Java applications.
- Support TRACE, DEBUG, INFO, WARN and ERROR severity levels.
- Separate event creation, filtering, formatting and output.
- Support multiple output destinations through pluggable handlers.
- Provide built-in console and file handlers.
- Allow applications to register and remove handlers at runtime.
- Support custom handlers and formatters.
- Introduce asynchronous logging with bounded queueing.
- Keep optional persistence integrations separate from the core.

## Technology

| Component | Technology |
|---|---|
| Language target | Java 21 |
| Build system | Apache Maven |
| Testing | JUnit Jupiter 5 |
| Packaging | Maven JAR |

## Current implementation

| Component | Status |
|---|---|
| `LogLevel` | Implemented |
| `LogEvent` | Implemented |
| `LogHandler` SPI | Implemented |
| `LogFormatter` SPI | Implemented |
| `DefaultLogFormatter` | Implemented |
| `ConsoleLogHandler` | Implemented |
| `FileLogHandler` | Implemented |
| Public `Logger` API | Implemented |
| `DefaultLogger` | Implemented |
| `LoggerFactory` | Implemented |
| `LoggerContext` | Implemented |
| `SynchronousLogPipeline` | Implemented |
| Runtime handler registration and removal | Implemented |
| Asynchronous dispatcher | Planned |
| Context flush and shutdown (`LoggerContext`) | Implemented |
| Database persistence handler | Not implemented |

## Basic usage

Create a formatter, configure the handlers, and obtain a logger through
`LoggerFactory`:

```java
LogFormatter formatter = new DefaultLogFormatter();

LogHandler consoleHandler =
        new ConsoleLogHandler(formatter, System.out);

LogHandler fileHandler =
        new FileLogHandler(Path.of("logs/application.log"), formatter);

Logger logger = LoggerFactory.create(
        "application",
        LogLevel.INFO,
        List.of(consoleHandler, fileHandler)
);

logger.info("Application started");
logger.error("An operation failed", exception);
```

`FileLogHandler` throws `IOException` from its constructor if the file
cannot be opened. Each event is flushed to the file as it is logged.
A `Logger` from `LoggerFactory.create()` never closes its handlers; close
them yourself. To have shutdown handled for you, use
`LoggerFactory.createContext()`: `LoggerContext.close()` (also usable in
try-with-resources) closes every handler still registered, after which
logging is a no-op. Handlers removed earlier are not closed.
