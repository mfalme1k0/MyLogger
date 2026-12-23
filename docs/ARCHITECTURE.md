# Architecture

## 1. Overview

MyLogger is a synchronous Java logging library designed around a small
public API, immutable log events, a dispatch pipeline and pluggable
output handlers.

Its central architectural boundary separates the creation and processing
of log events from the destinations that consume them.

The core does not need to know whether an event is written to a terminal,
a file, a database or a custom destination.

## 2. Architectural components

### Public API

Package: `com.mfalme1k0.logger.api`

The public API is the entry point for application developers.

#### Logger

`Logger` exposes severity-specific logging methods:

- `trace`
- `debug`
- `info`
- `warn`
- `error`

Each method accepts a message and an overload that accepts a `Throwable`.

The interface does not expose concrete handler or pipeline
implementations.

#### DefaultLogger

`DefaultLogger` implements `Logger`.

Its responsibilities are:

- Retain the logger name.
- Create a `LogEvent` for each logging call.
- Capture the current timestamp.
- Capture the calling thread name.
- Delegate publication to `SynchronousLogPipeline`.

It does not perform output I/O or manage handler resources.

#### LoggerFactory

`LoggerFactory` assembles logger instances.

It exposes two construction paths:

- `create(...)` returns a `Logger`.
- `createContext(...)` returns a `LoggerContext`.

Both paths construct a synchronous pipeline using the supplied threshold
and initial handler list.

The factory does not own or close the supplied handlers.

#### LoggerContext

`LoggerContext` exposes the logger and runtime handler management.

Its responsibilities are:

- Provide access to the associated `Logger`.
- Register a handler using `addHandler`.
- Remove a handler using `removeHandler`.

It delegates registry operations to the associated pipeline. It is not
currently a general application lifecycle or shutdown framework.

### Core

Package: `com.mfalme1k0.logger.core`

The core contains the logging domain and event-processing logic.

#### LogLevel

Package: `core.level`

Defines the supported severity levels:

- TRACE
- DEBUG
- INFO
- WARN
- ERROR
- OFF

Each level has an explicit severity value. `OFF` represents a disabled
threshold, not an event severity.

The `allows` method determines whether an event level meets a configured
threshold.

#### LogEvent

Package: `core.event`

An immutable Java record representing a logging event.

Its fields are:

- `timestamp`
- `level`
- `loggerName`
- `message`
- `throwable`
- `threadName`

The timestamp and thread name are supplied by the event creator. This
keeps event construction deterministic and testable.

The record prevents reassignment of its component references. It does not
deep-copy the referenced `Throwable`.

#### SynchronousLogPipeline

Package: `core.pipeline`

The synchronous pipeline is responsible for:

- Applying the configured severity threshold.
- Dispatching accepted events to registered handlers.
- Maintaining the handler registry.
- Supporting runtime handler registration and removal.

The pipeline uses a `CopyOnWriteArrayList` for its handler registry.
This allows publication to iterate over a stable snapshot while
registration and removal take place concurrently.

Handler mutations are synchronized so that duplicate detection and
registration are atomic with respect to other mutations.

Handler identity is used for duplicate detection and removal. Two
different handler instances are distinct even if they compare equal
through `equals()`.

Publication is sequential within each invocation and follows the
handler order in that invocation's snapshot.

A handler removed after a publication has obtained its snapshot may
still receive that in-progress event. Later publications use a newer
snapshot.

The registry's thread-safety does not guarantee that handler
implementations are thread-safe. Separate application threads may
publish concurrently and invoke the same handler concurrently.

The current failure policy is fail-fast: an exception from a handler
propagates to the caller and prevents subsequent handlers in that
publication from receiving the event.

### Service Provider Interfaces (SPI)

Package: `com.mfalme1k0.logger.spi`

The SPI defines contracts that implementations can provide without
changing the core.

#### LogHandler

Package: `spi.handler`

Receives a `LogEvent` through `publish`.

It also exposes:

- `flush()` for flushing buffered output.
- `close()` for handler shutdown.

The current default `close()` implementation invokes `flush()`.

Concrete handlers are responsible for their own resource management
and concurrency guarantees.

The pipeline and context do not automatically close handlers.

#### LogFormatter

Package: `spi.formatter`

Defines a single operation:

`String format(LogEvent event)`

A formatter converts an event into text. It does not perform output I/O.

### Built-in handlers

Package: `com.mfalme1k0.logger.handlers`

#### ConsoleLogHandler

Writes formatted events to an injected `PrintStream`.

The stream is externally owned. Closing the handler flushes the stream
but does not close it.

#### FileLogHandler

Writes formatted events to a UTF-8 file using append mode.

It creates missing parent directories and owns its writer. Its
publication, flushing and closing operations are synchronized.

I/O failures are exposed through `LogFileException`.

Custom handlers can implement `LogHandler` without modifying the core.

### Formatters

Package: `com.mfalme1k0.logger.formatters`

#### DefaultLogFormatter

Formats the timestamp, severity, thread name, logger name and message.
When an event has a `Throwable`, its stack trace is appended.

### Internal infrastructure

Package: `com.mfalme1k0.logger.internal`

Reserved for implementation details that should not become part of the
public API without a clear use case. Asynchronous dispatch, queue
management, and lifecycle coordination are implemented in
`core.pipeline` (`AsyncLogPipeline`, `SynchronousLogPipeline`) rather
than under `internal` for discoverability during early development.

## 3. Synchronous event flow

```text
Application
    |
    v
Logger
    |
    | Creates LogEvent
    v
SynchronousLogPipeline
    |
    | Applies severity threshold
    | Obtains handler iteration snapshot
    v
Registered LogHandlers
    |
    +-------------------+-------------------+
    |                   |                   |
    v                   v                   v
Console handler    File handler       Custom handler
    |                   |                   |
    v                   v                   v
Console output      File output       Custom destination