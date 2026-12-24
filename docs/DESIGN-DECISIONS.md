# Design Decisions

This document records important architectural decisions and their rationale.

It describes the intended design and current implementation boundaries. Implementation behaviour should also be verified by the test suite.

## 1. Java 21 baseline

**Decision:** Target Java 21.

**Rationale:** Establish a modern LTS Java baseline while keeping the library compatible with Java 21 consumers.

The Maven compiler uses `--release 21`.

## 2. Maven build

**Decision:** Use Maven for dependency management, compilation, testing, and packaging.

**Rationale:** A conventional build system makes the project straightforward to build and consume in Java environments.

## 3. JUnit Jupiter

**Decision:** Use JUnit 5 (Jupiter).

**Rationale:** Keep a single test framework and avoid unnecessary test dependencies.

## 4. Explicit severity values

**Decision:** Give each `LogLevel` an explicit severity value.

**Rationale:** Filtering should depend on defined severity semantics, not incidental enum ordering.

`OFF` is a threshold that disables logging. It is not a valid event level.

## 5. Immutable event representation

**Decision:** Represent log events using a Java record.

**Rationale:** Events should be straightforward to construct, inspect, pass between components, and test.

The event creator supplies the timestamp and thread name. Diagnostic context and markers are captured into the event so that later processing does not depend on mutable thread-local state.

The record is structurally immutable, but its optional `Throwable` reference is not deeply immutable.

## 6. Handler SPI

**Decision:** Define a small `LogHandler` interface with `publish`, `flush`, and `close`.

**Rationale:** Output destinations need a common contract without requiring the core to depend on concrete implementations.

Concrete handlers remain responsible for their own resource management and concurrency guarantees.

## 7. Formatter SPI

**Decision:** Define a `LogFormatter` interface with one `format(LogEvent)` operation.

**Rationale:** Formatting should remain independent of output I/O and destination management.

Different formatter implementations can provide human-readable, structured, or custom output.

## 8. One initial Maven artifact

**Decision:** Keep the project in one Maven artifact rather than splitting it into multiple modules.

**Rationale:** The current implementation is small enough to maintain as one artifact. Module boundaries should be introduced when independent distribution or dependency isolation justifies them.

The SLF4J integration currently ships with the same artifact. A separate integration module can be considered if dependency isolation becomes a practical requirement.

## 9. Test-driven development

**Decision:** Use RED-GREEN-REFACTOR as the normal implementation workflow.

**Rationale:** Tests should establish behaviour before production code is written. This is especially important for event delivery, concurrency, error handling, and resource lifecycle behaviour.

The test suite is the executable specification for implementation behaviour.

## 10. Synchronous dispatch as the foundation

**Decision:** Implement synchronous dispatch before asynchronous dispatch.

**Rationale:** A synchronous pipeline provides a simpler baseline for defining event delivery, threshold evaluation, handler ordering, and resource behaviour.

Asynchronous dispatch can then reuse the same event and handler abstractions while introducing queueing and worker lifecycle concerns.

## 11. Shared pipeline contract

**Decision:** Define `LogPipeline` as the common contract for synchronous and asynchronous dispatch.

**Rationale:** The logger and context should not need to depend on a particular dispatch implementation.

The factory can select the pipeline while the public API remains consistent.

## 12. Bounded asynchronous queue

**Decision:** Use a bounded `ArrayBlockingQueue` and a single worker thread for asynchronous dispatch.

**Rationale:** A bounded queue places an explicit limit on queued events and prevents memory consumption from growing without bound when destinations cannot keep up.

A single worker provides sequential queue consumption and preserves processing order within one pipeline.

It does not establish a global ordering guarantee across independent pipelines or concurrent application threads.

## 13. Explicit asynchronous overflow policy

**Decision:** Provide `BLOCK` and `DROP` overflow policies.

**Rationale:** Queue saturation requires an explicit trade-off.

- `BLOCK` applies backpressure to publishing threads.
- `DROP` avoids waiting but intentionally discards events when capacity is unavailable.

Neither policy makes the queue durable. Applications must select the behaviour that best matches their logging requirements.

Dropped-event accounting and reporting make saturation visible.

## 14. Asynchronous lifecycle coordination

**Decision:** Coordinate flush and close through the pipeline and context lifecycle.

**Rationale:** A worker thread introduces pending work that must be accounted for during shutdown.

Flush waits for queued work to be processed before flushing handlers. Close drains remaining work, closes registered handlers, and joins the worker.

Explicit context closure is preferred over relying only on JVM shutdown hooks.

## 15. Runtime threshold control

**Decision:** Allow the active severity threshold to change at runtime.

**Rationale:** Applications may need to increase or reduce diagnostic output without reconstructing the entire logging configuration.

The context exposes threshold changes through the pipeline abstraction.

## 16. Runtime handler management

**Decision:** Expose handler registration and removal through `LoggerContext`.

**Rationale:** Applications may need to activate a destination only after a dependent resource has initialized.

The public `Logger` interface remains focused on logging calls. The context provides the additional configuration and lifecycle operations.

## 17. Copy-on-write handler registry

**Decision:** Use `CopyOnWriteArrayList` for the handler registry and synchronize handler mutations.

**Rationale:** Handler registration and removal are expected to be less frequent than event publication.

Copy-on-write storage allows publication to iterate over a stable snapshot while handlers are added or removed.

Synchronized mutation operations make duplicate detection and registration atomic with respect to other mutations.

Duplicate detection and removal use object identity rather than `equals()`.

A handler removed after a publication has obtained its snapshot may still receive that in-progress event. Later publications use the updated registry.

The registry's thread-safety does not guarantee thread-safety of handler implementations.

## 18. Handler failure isolation

**Decision:** Isolate handler failures during dispatch.

**Rationale:** A failure in one output destination should not automatically prevent other registered destinations from receiving the same event.

This is particularly important when an application uses multiple destinations with different operational characteristics.

Failure isolation does not guarantee successful output. Applications should still monitor destination health and investigate handler failures.

## 19. Explicit handler ownership

**Decision:** Registering or removing a handler does not silently transfer or terminate ownership of its resources.

**Rationale:** The application constructs and supplies handlers. Automatically closing a handler during removal could invalidate a resource still used elsewhere.

The context coordinates closure of handlers still registered at shutdown. The caller remains responsible for handlers removed before that point.

The console handler also respects the external ownership of its injected output stream.

## 20. Parameterized messages

**Decision:** Support `{}` placeholders and argument-based logging methods.

**Rationale:** Parameterized messages avoid requiring applications to concatenate values before every logging call and provide a consistent logging API.

Throwable extraction from supported varargs calls allows exception information to accompany the formatted message.

## 21. Lazy message suppliers

**Decision:** Support `Supplier<String>` logging methods.

**Rationale:** Some messages require expensive computation. A supplier allows the message to be constructed only when the corresponding severity is enabled.

This avoids unnecessary work for filtered events.

## 22. MDC and event context snapshots

**Decision:** Provide thread-local mapped diagnostic context and capture it into each event.

**Rationale:** Applications need a way to associate request or operation metadata with logging calls.

Capturing a snapshot during event creation ensures asynchronous processing uses the originating call's context rather than the worker thread's context.

## 23. Markers

**Decision:** Provide thread-local markers and capture them into each event.

**Rationale:** Markers allow applications to classify events with additional labels, such as audit-related or security-related activity, without changing the core severity model.

Markers are event metadata and are rendered by the supported formatters.

## 24. JSON Lines formatting

**Decision:** Provide a JSON Lines formatter alongside the human-readable formatter.

**Rationale:** Structured output is useful when logs are consumed by external processing and aggregation tools.

Formatting remains a handler-independent concern. The same event can be rendered differently by different handlers.

## 25. Rolling file output

**Decision:** Provide a size-based rolling file handler.

**Rationale:** Applications writing continuously to a file need a way to limit the size of the active output file and retain earlier files.

Rotation belongs in the handler rather than the logging API or dispatch pipeline.

## 26. Per-handler filtering

**Decision:** Implement level filtering as a handler wrapper.

**Rationale:** A global pipeline threshold is not sufficient when different destinations require different severity levels.

A wrapper can apply a destination-specific threshold while preserving the shared pipeline.

## 27. Named logger registry

**Decision:** Allow named loggers to share a configured pipeline.

**Rationale:** Logger names provide useful source identification for application subsystems without requiring each subsystem to construct independent logging infrastructure.

## 28. Injectable clock

**Decision:** Allow the logger implementation to receive a `Clock`.

**Rationale:** Time-dependent event creation should be deterministic in tests.

An injectable clock makes timestamp behaviour testable without relying on the system clock.

## 29. JVM shutdown hook

**Decision:** Provide an optional context shutdown-hook helper.

**Rationale:** Applications may need best-effort cleanup when the JVM exits.

A shutdown hook is a convenience, not a replacement for explicit resource lifecycle management. Applications should close contexts as part of their normal shutdown process.

## 30. SLF4J 2.x service-provider integration

**Decision:** Integrate with SLF4J 2.x through its service-provider mechanism.

**Rationale:** Many Java libraries use SLF4J rather than a particular logging implementation. Supporting its provider mechanism allows those libraries to route logging through MyLogger without changing their logging calls.

The integration is initialized against a configured MyLogger context. SLF4J MDC is bridged to MyLogger's diagnostic context.

Keeping the integration in the current artifact avoids introducing another module before dependency isolation requires it.

## 31. No database persistence handler yet

**Decision:** Do not introduce database persistence as part of the current core implementation.

**Rationale:** Database logging introduces storage lifecycle, failure, transaction, schema, and backpressure concerns.

It should be developed as a separate integration when there is a concrete use case, rather than increasing the core's responsibilities prematurely.

## 32. Performance claims require measurement

**Decision:** Do not publish performance claims without repeatable benchmarks.

**Rationale:** Synchronous and asynchronous logging have different costs and trade-offs. Queue capacity, handler behaviour, message formatting, and contention can materially change performance.

Benchmarking should use a reproducible workload and compare equivalent configurations before drawing conclusions.