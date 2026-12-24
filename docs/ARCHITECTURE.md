# Architecture

## 1. Overview

MyLogger is a Java logging library built around a small public API, immutable log events, interchangeable dispatch pipelines, and pluggable output handlers.

Its central architectural boundary separates four responsibilities:

1. **Logging API** — accepts application logging calls.
2. **Event creation** — captures the information associated with a logging call.
3. **Dispatch pipeline** — applies filtering and coordinates event delivery.
4. **Handlers and formatters** — transform events into output and deliver them to destinations.

The core does not need to know whether an event is written to a terminal, a file, or a custom destination.

MyLogger supports synchronous and asynchronous dispatch. Both paths use the same event and handler abstractions.

## 2. Architectural overview

```text
Application
    |
    v
Logger API
    |
    v
DefaultLogger
    |
    | Creates LogEvent
    v
LogPipeline
    |
    +-----------------------------+
    |                             |
    v                             v
SynchronousLogPipeline       AsyncLogPipeline
    |                             |
    |                             v
    |                       Bounded event queue
    |                             |
    |                             v
    |                       Worker thread
    |                             |
    +--------------+--------------+
                   |
                   v
             LogHandlers
                   |
          +--------+--------+
          |        |        |
          v        v        v
        Console   File   Custom
        output   output  destination
```

## 3. Public API

Package: `com.mfalme1k0.logger.api`

The public API is the entry point for application developers.

### Logger

`Logger` exposes severity-specific logging methods:

- `trace`
- `debug`
- `info`
- `warn`
- `error`

The API supports parameterized messages, optional exceptions, and lazy message suppliers.

The interface does not expose concrete handler or pipeline implementations.

### DefaultLogger

`DefaultLogger` implements `Logger`.

Its responsibilities include:

- Retaining the logger name.
- Creating a `LogEvent` for each accepted logging call.
- Capturing the event timestamp and calling thread.
- Incorporating diagnostic context and markers.
- Delegating event publication to the configured pipeline.

The logger does not perform destination-specific output I/O.

### LoggerFactory

`LoggerFactory` assembles logger instances and their supporting infrastructure.

The main construction paths include:

- `create(...)` for a logger.
- `createContext(...)` for a synchronous logging context.
- `createAsync(...)` for asynchronous logger construction.
- `createAsyncContext(...)` for an asynchronous logging context.

The context-oriented paths expose runtime management and lifecycle operations.

### LoggerContext

`LoggerContext` provides access to a logger and its associated pipeline.

Its responsibilities include:

- Returning the root logger.
- Creating or retrieving named loggers.
- Registering and removing handlers.
- Reading and changing the active threshold.
- Flushing registered handlers.
- Coordinating shutdown.
- Optionally registering a JVM shutdown hook.

The context is the application-facing lifecycle boundary for a configured logging instance.

Closing a context is a lifecycle operation: it stops further logging, coordinates pipeline shutdown, and closes the handlers still registered with it. Removed handlers are not automatically closed by the context.

Applications should therefore manage the lifecycle of handlers they remove.

## 4. Event model

Package: `com.mfalme1k0.logger.core.event`

### LogEvent

`LogEvent` is an immutable Java record representing a logging event.

The event captures the information required by the dispatch and formatting layers, including:

- Timestamp.
- Severity level.
- Logger name.
- Message.
- Optional throwable.
- Calling thread name.
- Diagnostic context (MDC).
- Markers.

The event creator supplies environmental information such as timestamp and thread name. This keeps the event model straightforward to test.

The record is structurally immutable. Its optional `Throwable` reference is not deeply immutable.

Diagnostic context and marker information are captured as event data so that asynchronous processing does not depend on the originating thread's later context state.

## 5. Dispatch pipelines

Package: `com.mfalme1k0.logger.core.pipeline`

`LogPipeline` defines the common contract used by synchronous and asynchronous dispatch.

The pipeline is responsible for threshold evaluation, handler coordination, runtime handler management, and lifecycle operations.

### SynchronousLogPipeline

The synchronous pipeline dispatches accepted events on the publishing thread.

Its responsibilities include:

- Applying the configured severity threshold.
- Maintaining the handler registry.
- Dispatching accepted events to registered handlers.
- Supporting runtime registration and removal.
- Coordinating flushing and closure.

The handler registry uses `CopyOnWriteArrayList`.

This allows publication to iterate over a stable snapshot while registration and removal take place concurrently.

Handler mutations are synchronized. Duplicate detection and removal use object identity rather than `equals()`.

Publication follows the handler order in the snapshot used by that invocation.

The registry's thread-safety does not automatically make handler implementations thread-safe. Concurrent application threads may publish to the same handler concurrently.

Handler failures are isolated so that a failure in one destination does not prevent the remaining handlers from receiving the event.

### AsyncLogPipeline

The asynchronous pipeline separates event publication from handler execution.

Its main components are:

- A bounded `ArrayBlockingQueue`.
- A single daemon worker thread.
- Registered handlers.
- A configured overflow policy.

The publishing thread submits events to the queue. The worker consumes queued events and dispatches them to handlers.

A single worker preserves queue processing order within the pipeline. This is not a global ordering guarantee across multiple independent pipelines or application threads.

#### Queue capacity

The queue is bounded to control memory consumption and prevent an unbounded backlog when output destinations cannot keep up with incoming events.

Applications select the queue capacity during construction.

#### Overflow policies

`OverflowPolicy` defines behaviour when the queue is full:

- `BLOCK` — the publishing thread waits for queue capacity.
- `DROP` — the event is discarded instead of waiting.

Dropped-event accounting and reporting provide visibility into events discarded because of queue saturation.

These policies represent a throughput and backpressure trade-off. Neither makes asynchronous logging durable.

#### Flush

A flush coordinates with queued work so that pending events are processed before the registered handlers are flushed.

Applications should call flush at appropriate lifecycle boundaries when they need to wait for buffered output.

#### Close

Closing the asynchronous pipeline stops further publication, drains remaining queued work, closes registered handlers, and joins the worker.

Applications should close contexts explicitly rather than relying exclusively on JVM shutdown behaviour.

## 6. Filtering and runtime management

### Severity threshold

The configured threshold determines the minimum severity accepted by the pipeline.

The threshold can be changed at runtime through `LoggerContext`.

`LogLevel.OFF` disables logging.

### LevelFilterHandler

`LevelFilterHandler` wraps another handler and applies a destination-specific minimum severity.

This allows different destinations to receive different subsets of events without creating separate logger pipelines.

### LoggerRegistry

`LoggerRegistry` provides named loggers that share the same configured pipeline.

For example, an application can use:

- `application.db`
- `application.http`
- `application.service`

These names distinguish event sources without requiring independent handler configurations.

### Lazy messages

The API supports `Supplier<String>` messages.

A supplier can avoid expensive message construction when its corresponding severity is disabled by the active threshold.

## 7. Diagnostic context and markers

### MDC

MDC provides thread-local diagnostic context.

Applications can attach contextual values such as request identifiers or user-defined correlation values.

The context is captured into each event when it is created. This allows the event to retain its originating context when processed asynchronously.

### Markers

Markers provide additional event labels.

They are maintained as thread-local context and captured onto events. The formatters can include marker information in human-readable and JSON output.

Both MDC and markers are event metadata, not global mutable state shared by the asynchronous worker.

## 8. Handlers and formatters

### LogHandler SPI

Package: `com.mfalme1k0.logger.spi.handler`

`LogHandler` defines the destination contract.

It exposes:

- `publish(LogEvent)` to receive an event.
- `flush()` to flush buffered output.
- `close()` to release resources.

Concrete handlers are responsible for their own resource management and concurrency guarantees.

The context coordinates the lifecycle of handlers that remain registered when it is closed.

### LogFormatter SPI

Package: `com.mfalme1k0.logger.spi.formatter`

`LogFormatter` defines:

`String format(LogEvent event)`

A formatter converts an event into text. It does not perform output I/O.

### Built-in handlers

Package: `com.mfalme1k0.logger.handlers`

#### ConsoleLogHandler

Writes formatted events to an injected `PrintStream`.

The stream is externally owned. Closing the handler flushes the stream but does not close it.

#### FileLogHandler

Writes formatted events to a UTF-8 file using append mode.

It creates missing parent directories and owns its writer. Its publication, flushing, and closing operations are synchronized.

I/O failures are exposed through `LogFileException`.

#### RollingFileLogHandler

Provides size-based file rotation with numbered archives.

It allows applications to limit the size of an active log file while retaining previous output files.

#### RateLimitHandler

Wraps a handler and limits the number of events passed through during a configured time window.

This is useful when an application needs to limit repetitive output.

### Built-in formatters

Package: `com.mfalme1k0.logger.formatters`

#### DefaultLogFormatter

Produces human-readable output containing event metadata and the message. Throwable information is included when present.

#### JsonLogFormatter

Produces JSON Lines output, with one structured JSON record per event.

This format is suitable for downstream log processing and aggregation.

## 9. SLF4J integration

MyLogger provides an SLF4J 2.x service-provider integration.

The provider allows applications and libraries that use the SLF4J API to route logging calls through a configured MyLogger context.

`LoggingSystem` provides the initialization entry point.

SLF4J MDC operations are bridged to MyLogger's diagnostic context.

The integration allows MyLogger to serve as the logging implementation for an application without requiring every dependency to use the MyLogger-specific API directly.

## 10. Lifecycle and resource ownership

Resource ownership is explicit.

- The console handler does not own its injected `PrintStream`.
- The file handler owns its file writer.
- A context coordinates the lifecycle of handlers registered with its pipeline.
- Removing a handler does not automatically close it.
- Applications remain responsible for handlers they remove.
- Context closure is the normal coordinated shutdown boundary.

A JVM shutdown hook is available as a best-effort cleanup mechanism. It should complement, not replace, explicit lifecycle management.

## 11. Extension points

Applications can extend MyLogger through:

- Custom `LogHandler` implementations.
- Custom `LogFormatter` implementations.
- Handler wrappers that implement filtering or other destination policies.

The separation between event creation, dispatch, formatting, and output is intended to make these extensions possible without modifying the public logging API.

## 12. Current boundaries

MyLogger is currently a single Maven artifact targeting Java 21.

The project does not currently include a database persistence handler.

Asynchronous dispatch is in-process and is not a durable message queue. Events may be lost under process failure, and events selected for dropping under queue saturation are intentionally discarded.

The project is pre-1.0. Public API and internal design may evolve as reliability testing and practical usage reveal additional requirements.