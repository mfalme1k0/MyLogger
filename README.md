# MyLogger

A lightweight, extensible Java logging library built around immutable log
events, a small public API, and pluggable output handlers.

The project separates logging API usage, event processing, formatting and
output destinations. It is being developed as a reusable Java library.

> **Development status:** Early development. The synchronous logging
> foundation is implemented. Asynchronous dispatch, configuration assembly
> and coordinated lifecycle management remain under development.
> Not yet recommended for production use.

## Project goals

- Provide a simple logging API for Java applications.
- Support TRACE, DEBUG, INFO, WARN and ERROR severity levels.
- Separate event creation, filtering, formatting and output.
- Support multiple output destinations through pluggable handlers.
- Provide built-in console and file handlers.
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
| `SynchronousLogPipeline` | Implemented |
| Asynchronous dispatcher | Planned |
| Coordinated lifecycle management | Planned |
| Configuration and logger assembly | Planned |

## Architecture

The current synchronous event path is:

```text
Application
    |
    v
DefaultLogger
    |
    | Creates LogEvent
    v
SynchronousLogPipeline
    |
    | Applies severity threshold
    v
Configured LogHandlers
    |
    +--------------------+
    |                    |
    v                    v
ConsoleLogHandler   FileLogHandler
    |                    |
    v                    v
Console output       File output