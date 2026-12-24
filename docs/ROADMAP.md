# Roadmap

This roadmap distinguishes implemented functionality from planned work.

A stage is considered complete when its implementation and associated tests have been committed. Planned work is not a commitment to a particular release date.

## Stage 0 — Project foundation

**Status: Complete**

- Maven project initialized.
- Java 21 compilation target configured.
- JUnit Jupiter configured.
- Initial package structure established.

## Stage 1 — Severity model

**Status: Complete**

- Implement `LogLevel`.
- Define TRACE, DEBUG, INFO, WARN, ERROR and OFF.
- Define explicit severity values.
- Implement threshold evaluation.
- Test invalid and disabled levels.

## Stage 2 — Event model

**Status: Complete**

- Implement immutable `LogEvent` record.
- Define timestamp, level, logger name, message, throwable and thread name.
- Validate required fields.
- Reject OFF as an event level.
- Test value-based equality and validation.

## Stage 3 — Handler SPI

**Status: Complete**

- Define `LogHandler`.
- Define event publication.
- Define default flush and close operations.
- Test the handler contract.

Concrete handler lifecycle behaviour is covered separately.

## Stage 4 — Formatter SPI and default formatter

**Status: Complete**

- Define `LogFormatter`.
- Implement `DefaultLogFormatter`.
- Format event metadata.
- Append Throwable stack traces.
- Escape CR/LF in logger name and message to prevent log forging.
- Test formatting behaviour.

## Stage 5 — Console handler

**Status: Complete**

- Implement console output.
- Support injected output streams.
- Define stream ownership.
- Test output, flushing and closure behaviour.

## Stage 6 — File handler

**Status: Complete**

- Implement file output.
- Support append and file creation.
- Create missing parent directories.
- Use UTF-8 output.
- Flush after each publish.
- Test publication, flushing, closure and invalid lifecycle operations.
- Introduce `LogFileException` for I/O failures.

## Stage 7 — Public logger API

**Status: Complete**

- Define the consumer-facing `Logger` interface.
- Support severity-specific logging methods.
- Support optional exceptions.
- Tolerate null messages at the API boundary.
- Keep handler and pipeline details out of the interface.

## Stage 8 — Synchronous pipeline

**Status: Complete**

- Implement `SynchronousLogPipeline`.
- Apply configured severity thresholds.
- Dispatch accepted events to multiple handlers.
- Preserve configured handler order.
- Reject null configuration and events.
- Reject duplicate handler instances at construction and registration.
- Support concurrent publication and handler-registry mutation.
- Use stable handler snapshots during publication.
- Isolate handler failures so one broken destination does not stop others.

## Stage 9 — Default logger

**Status: Complete**

- Implement `DefaultLogger`.
- Capture event timestamps.
- Capture calling thread names.
- Construct `LogEvent` instances.
- Delegate event delivery to the pipeline abstraction.
- Test severity methods and Throwable overloads.

## Stage 10 — Logger assembly and runtime handler management

**Status: Complete**

- Implement `LoggerFactory.create()` for constructing a logger.
- Implement `LoggerFactory.createContext()` for constructing a runtime-manageable logging context.
- Implement `LoggerContext.logger()`.
- Support runtime handler registration and removal.
- Reject duplicate registration of the same handler instance.
- Use identity-based removal.
- Define behaviour for absent handlers and null arguments.
- Test concurrent registration and publication.
- Document snapshot semantics and handler ownership.

## Stage 11 — Lifecycle management

**Status: Complete**

- Introduce `LogPipeline` as the shared contract for synchronous and asynchronous paths.
- Context-level `flush()` coordinates handler flushing.
- Context-level `close()` stops logging and closes currently registered handlers.
- Logging and registration after shutdown are no-ops or rejected according to the operation.
- Removed handlers are not closed by the context.
- Close is idempotent and continues when individual handlers fail to close.
- Cover flush, close and concurrency behaviour with tests.

## Stage 12 — Asynchronous dispatcher

**Status: Complete**

- Implement `AsyncLogPipeline` with a bounded `ArrayBlockingQueue`.
- Use a single daemon worker thread for queue consumption.
- Implement `OverflowPolicy.BLOCK` and `OverflowPolicy.DROP`.
- Add dropped-event accounting and reporting.
- Coordinate flush with queue processing and handler flushing.
- Drain remaining work during close.
- Close handlers and join the worker.
- Add asynchronous factory and context construction paths.
- Test ordering, drop policy, drain-on-close and handler isolation.

## Stage 13 — Structured logging features

**Status: Complete**

- Parameterized message API with `{}` placeholders.
- Last-argument Throwable extraction from supported varargs patterns.
- Thread-local MDC with snapshots on each `LogEvent`.
- Human-readable rendering of non-empty context.
- `JsonLogFormatter` for JSON Lines output.
- Skip formatting when the event is disabled by the threshold.

## Stage 14 — Runtime control and rolling files

**Status: Complete**

- `LogPipeline.getThreshold()` and `setThreshold()`.
- Runtime threshold changes through `LoggerContext`.
- `RollingFileLogHandler` with size-based rotation and numbered archives.
- Tests for threshold changes and rolling behaviour.

## Stage 15 — Registry, filters and lazy messages

**Status: Complete**

- `LoggerRegistry` and `LoggerContext.getLogger(name)` for named loggers sharing a pipeline.
- `LevelFilterHandler` for per-destination minimum levels.
- `Supplier<String>` overloads so expensive messages are skipped when disabled.
- Source and Javadoc JAR packaging.

## Stage 16 — Markers, rate limiting, clock and shutdown

**Status: Complete**

- Thread-local `Markers` snapshotted onto `LogEvent`.
- Text and JSON formatters render markers.
- `RateLimitHandler` limits events per time window.
- `DefaultLogger` accepts an injectable `Clock`.
- `LoggerContext.registerShutdownHook()` provides best-effort JVM exit cleanup.

## Stage 17 — SLF4J 2.x integration

**Status: Complete**

- Implement SLF4J 2.x service-provider integration.
- Route SLF4J API calls through the configured MyLogger context.
- Bridge SLF4J MDC to MyLogger diagnostic context.
- Provide `LoggingSystem` initialization.

## Stage 18 — Reliability and performance validation

**Status: In progress / Planned**

Areas for further work:

- Expand the multi-handler failure test matrix.
- Add queue saturation stress tests under sustained load.
- Evaluate concurrent publication and shutdown under load.
- Establish JMH performance baselines for synchronous and asynchronous paths.
- Measure the costs of formatting, MDC, markers and handler combinations.
- Document benchmark methodology and results.
- Evaluate module descriptors and JPMS packaging.

These tasks improve confidence in the implementation; they should not be interpreted as evidence that existing features are unimplemented.

## Future possibilities

The following are exploratory ideas, not commitments for the next release:

- SQLite or other database persistence adapters.
- External destinations such as syslog or HTTP.
- Runtime configuration of formatters and handlers.
- Additional structured key-value argument APIs.
- Separate Maven modules if independent dependency management becomes necessary.

New features should be justified by actual requirements rather than introduced pre-emptively.

## Release direction

The current implementation is versioned `0.3.0-SNAPSHOT`.

Before a stable 1.0 release, priorities should be:

1. Strengthen reliability and concurrency validation.
2. Establish reproducible performance baselines.
3. Review public API consistency and lifecycle contracts.
4. Improve contributor and consumer documentation.
5. Define compatibility and release policies.

A stable release should reflect demonstrated behaviour and documented guarantees, not simply the completion of a feature checklist.