# Design Decisions

This document records architectural decisions and their rationale.
Implementation behaviour should also be verified by tests.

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

**Decision:** Use JUnit 5 (Jupiter).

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

The event creator supplies the timestamp and thread name. This keeps
environmental lookups outside the event model.

The record is structurally immutable, but its optional Throwable
reference is not deeply immutable.

## 6. Handler SPI

**Decision:** Define a small `LogHandler` interface with `publish`,
`flush` and `close`.

**Rationale:** Output destinations need a common contract without
requiring the core to depend on concrete implementations.

The interface provides default no-op flushing and a default close
operation that invokes `flush()`.

Concrete handlers remain responsible for their own resource management.

## 7. Formatter SPI

**Decision:** Define a `LogFormatter` interface with one
`format(LogEvent)` operation.

**Rationale:** Formatting should remain independent of output I/O and
destination management.

Different formatter implementations can provide human-readable,
structured or custom output.

## 8. One initial Maven artifact

**Decision:** Begin with one Maven artifact rather than splitting the
project into multiple modules.

**Rationale:** The current implementation is small. Module boundaries
should be introduced when independent distribution or dependency
isolation justifies them.

Optional persistence integrations can be separated later.

## 9. Test-driven development

**Decision:** Use RED-GREEN-REFACTOR as the normal implementation workflow.

**Rationale:** Tests should establish behaviour before production code
is written. This is especially important for event delivery,
concurrency, error handling and resource lifecycle behaviour.

## 10. Asynchronous delivery direction

**Decision:** Asynchronous logging is part of the intended feature set,
but follows the synchronous foundation.

**Current design direction:** A bounded queue and a single worker are
the starting point for preserving order and controlling resource use.

Queue saturation, failure handling, flushing and shutdown guarantees
must be validated through tests before the design is final.

This does not imply crash-durable asynchronous logging.

## 11. Synchronous pipeline ownership

**Decision:** Keep `SynchronousLogPipeline` responsible for threshold
filtering and sequential handler dispatch.

**Rationale:** The logger should create events, while the pipeline
coordinates their delivery. This keeps the public API independent of
handler implementations.

The pipeline takes an immutable snapshot of the supplied handler list.
This prevents later changes to the caller's list from changing the
pipeline's configured destinations.

The pipeline does not own handler lifecycle.

## 12. Fail-fast synchronous dispatch

**Decision:** Propagate handler failures and stop dispatching the current
event to subsequent handlers.

**Rationale:** The initial synchronous implementation should not silently
swallow output failures or introduce an unvalidated error-isolation
mechanism.

This is the current implementation policy, not necessarily the final
policy for asynchronous dispatch.

## 13. Logger and pipeline separation

**Decision:** Keep `DefaultLogger` dependent on the synchronous pipeline
rather than concrete handlers.

**Rationale:** The logger is responsible for event creation and the
pipeline is responsible for filtering and dispatch.

A future configuration or factory layer can assemble these components
without changing the consumer-facing `Logger` contract.

## 14. Handler resource ownership

**Decision:** Concrete handlers manage their own resources. The current
pipeline does not close handlers.

**Rationale:** The console handler receives an externally owned stream,
while the file handler owns its writer. Resource ownership therefore
belongs with the concrete handler and its caller.

Coordinated lifecycle management remains future work.

## 15. Runtime handler management through LoggerContext

**Decision:** Introduce `LoggerContext` as the public handle for runtime
handler registration and removal.

**Rationale:** Applications may need to enable a destination only after
a dependent resource has initialized. For example, console and file
logging can start immediately, while a database handler is registered
after database initialization succeeds.

The existing `Logger` contract remains focused on logging calls.
`LoggerContext` exposes that logger and provides handler-management
operations.

`LoggerFactory.create()` continues to return a `Logger`.
`LoggerFactory.createContext()` provides the additional runtime
management capability.

The context does not currently coordinate handler shutdown or resource
ownership.

## 16. Copy-on-write handler registry

**Decision:** Use `CopyOnWriteArrayList` for the pipeline's handler
registry and synchronize handler mutations.

**Rationale:** Handler registration and removal are expected to be
infrequent compared with log publication. Copy-on-write storage allows
publication to iterate over a stable snapshot while handlers are added
or removed.

Synchronized mutation operations make duplicate detection and
registration atomic with respect to other mutations.

Duplicate detection and removal use object identity rather than
`equals()`. This ensures that removing one handler instance does not
accidentally remove a different instance that compares equal.

A handler removed after a publication has obtained its iteration
snapshot may still receive that in-progress event. Later publications
use the updated registry.

The registry's thread-safety does not guarantee thread-safety of
handler implementations. Concurrent logging calls may invoke the same
handler concurrently.

## 17. Handler ownership and runtime removal

**Decision:** Registering or removing a handler does not transfer or
terminate ownership of its resources.

**Rationale:** The application constructs and supplies handlers.
Automatically closing a handler during removal could invalidate a
resource still used elsewhere by the application.

The caller remains responsible for flushing and closing handlers when
appropriate.

Coordinated lifecycle management is a separate future concern.
