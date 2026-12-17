# MyLogger

A modular, extensible Java logging library designed around a small core,
pluggable output handlers and configurable event formatting.

The project aims to provide a reusable logging foundation for Java
applications without coupling the core logging API to particular output
destinations or persistence technologies.

> **Development status:** Early development. Core event and extension
> contracts are being established. The library is not yet ready for
> production use.

## Project goals

- Provide a simple logging API for Java applications.
- Support standard severity levels: TRACE, DEBUG, INFO, WARN and ERROR.
- Separate log event creation, filtering, formatting and output.
- Support multiple output destinations through pluggable handlers.
- Provide built-in console and file handlers.
- Support asynchronous logging with controlled queueing and lifecycle
  management.
- Allow custom handlers and formatters.
- Keep optional persistence integrations separate from the core library.

These are project goals, not a claim that all features are currently
implemented.

## Technology

| Component | Technology |
|---|---|
| Language target | Java 21 |
| Build system | Apache Maven |
| Testing | JUnit Jupiter 5 |
| Packaging | Maven JAR |

## Current implementation

The following components currently exist:

| Component | Status |
|---|---|
| `LogLevel` | Implemented |
| `LogEvent` | Implemented |
| `LogHandler` SPI | Initial contract implemented |
| `LogFormatter` SPI | Initial contract implemented |
| Public logger API | Not implemented |
| Logging pipeline | Not implemented |
| Console handler | Not implemented |
| File handler | Not implemented |
| Built-in formatter | Not implemented |
| Asynchronous dispatcher | Not implemented |
| Configuration and lifecycle management | Not implemented |

See [ROADMAP.md](docs/ROADMAP.md) for implementation progress.

## Architecture

The library is organized around a separation of concerns:

- **API:** the interface application developers will use to produce log
  events.
- **Core:** event models, severity levels, filtering and pipeline
  orchestration.
- **SPI:** extension contracts for handlers and formatters.
- **Handlers:** built-in output destinations such as console and files.
- **Internal infrastructure:** asynchronous dispatch, delivery and
  lifecycle management.

See [ARCHITECTURE.md](docs/ARCHITECTURE.md) for further detail.

## Build and test

Requirements:

- JDK 21 or newer.
- Apache Maven 3.9 or a compatible Maven installation.

Compile and run the test suite:

```bash
mvn clean test