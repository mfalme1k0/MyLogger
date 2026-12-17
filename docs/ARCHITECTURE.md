# Architecture

## 1. Overview

MyLogger is designed as a layered logging library.

Its central architectural boundary separates the creation and processing
of log events from the destinations that consume them.

The core should not need to know whether an event is written to a terminal,
a file, a database or a custom external destination.

## 2. Architectural components

### API

Package: `com.mfalme1k0.logger.api`

The public API will be the entry point for application developers.

Expected responsibilities:

- Obtain logger instances.
- Expose severity-specific logging methods.
- Accept messages and optional exceptions.
- Delegate accepted events to the configured logging pipeline.

Status: Not implemented.

### Core

Package: `com.mfalme1k0.logger.core`

The core contains the logging domain and orchestration logic.

Current components:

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

Planned core responsibilities include filtering, pipeline orchestration
and configuration.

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
Concrete handlers will be responsible for their own resource management
and lifecycle guarantees.

#### LogFormatter

Package: `spi.formatter`

Defines a single operation:

`String format(LogEvent event)`

A formatter converts an event into text. It does not perform output I/O.

Null handling, thread safety and other implementation guarantees must be
defined and tested for concrete formatter implementations.

### Built-in handlers

Package: `com.mfalme1k0.logger.handlers`

Planned initial destinations:

- Console handler.
- File handler.

Both will implement the handler SPI.

Custom handlers should be possible without modifying the core.

Status: Not implemented.

### Internal infrastructure

Package: `com.mfalme1k0.logger.internal`

Planned responsibilities:

- Asynchronous event dispatch.
- Queue management.
- Delivery coordination.
- Resource lifecycle and shutdown.

These are internal implementation details and should not become part of
the public API unless a clear use case requires it.

Status: Not implemented.

## 3. Intended event flow

The intended synchronous flow is:

```text
Application
    |
    v
Logger API
    |
    v
LogLevel threshold check
    |
    v
LogEvent creation
    |
    v
Logging pipeline
    |
    +-------------------+
    |                   |
    v                   v
Formatter           Formatter
    |                   |
    v                   v
Console handler     File handler