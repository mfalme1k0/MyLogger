# Design Decisions

This document records the current architectural decisions and their
rationale. It is not a substitute for implementation tests.

## 1. Java 21 baseline

**Decision:** Target Java 21.

**Rationale:** Establish a modern LTS Java baseline while keeping the
library compatible with Java 21 consumers.

The Maven compiler uses `--release 21`.

## 2. Maven build

**Decision:** Use Maven for dependency management, compilation, testing
and packaging.

**Rationale:** A conventional build system makes the project easy to
build and consume in Java environments.

## 3. JUnit Jupiter

**Decision:** Use JUnit 5 (Jupiter) for tests.

**Rationale:** Keep a single test framework and avoid unnecessary test
dependencies.

## 4. Explicit severity values

**Decision:** Give each `LogLevel` an explicit severity value.

**Rationale:** Filtering should depend on defined severity semantics,
not incidental enum ordering.

`OFF` is a threshold that disables logging. It is not a valid event level.

## 5. Immutable event representation

**Decision:** Represent log events using a Java record.

**Rationale:** Events should be straightforward to construct, inspect,
pass between components and test.

The event creator supplies the timestamp and thread name. This avoids
hiding environmental lookups inside the event model.

The record is structurally immutable, but its optional `Throwable`
reference is not deeply immutable.

## 6. Handler SPI

**Decision:** Define a small `LogHandler` interface with `publish`,
`flush` and `close`.

**Rationale:** Output destinations need a common contract without
requiring the core to depend on concrete implementations.

The interface currently provides default no-op flushing and a default
close operation that calls `flush()`.

Concrete handler lifecycle guarantees remain implementation
responsibilities.

## 7. Formatter SPI

**Decision:** Define a small `LogFormatter` interface with one
`format(LogEvent)` operation.

**Rationale:** Formatting should remain independent of output I/O and
destination management.

Different formatter implementations can later provide human-readable,
structured or custom output.

## 8. One initial Maven artifact

**Decision:** Begin with one Maven artifact rather than splitting the
project into multiple modules.

**Rationale:** The current implementation is small. Module boundaries
should be introduced when independent distribution or dependency
isolation justifies them.

Optional persistence integrations can be separated later.

## 9. Test-driven development

**Decision:** Follow strict RED-GREEN-REFACTOR.

**Rationale:** Tests should establish behaviour before production code
is written. This is especially important for event delivery,
concurrency, error handling and resource lifecycle behaviour.

## 10. Asynchronous delivery direction

**Decision:** Asynchronous logging is part of the intended initial
feature set, but its implementation follows the synchronous foundation.

**Current design direction:** A bounded queue and a single worker are
the starting point for preserving order and controlling resource use.

Queue saturation, failure handling, flushing and shutdown guarantees
must be validated through tests before the design is treated as final.

This decision does not imply crash-durable asynchronous logging.
EOF