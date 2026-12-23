# Roadmap

This roadmap distinguishes implemented functionality from planned work.
A stage is complete when its implementation and tests have been committed.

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
- Flush after each publish so crashes do not lose recent events.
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
- Test all severity methods and Throwable overloads.

## Stage 10 — Logger assembly and runtime handler management

**Status: Complete**

- Implement `LoggerFactory.create()` for constructing a logger.
- Implement `LoggerFactory.createContext()` for constructing a
  runtime-manageable logging context.
- Implement `LoggerContext.logger()`.
- Support runtime handler registration.
- Support runtime handler removal.
- Reject duplicate registration of the same handler instance.
- Use identity-based removal.
- Define behaviour for absent handlers and null arguments.
- Test concurrent registration and publication.
- Document snapshot semantics and handler ownership.

## Stage 11 — Lifecycle management

**Status: Complete**

- Introduce `LogPipeline` as the shared contract for sync and async paths.
- Context-level `flush()` reaches every registered handler.
- Context-level `close()` closes currently registered handlers and stops logging.
- Logging and registration after shutdown are no-ops / rejected.
- Removed handlers are not closed by the context.
- Close is idempotent and continues when individual handlers fail to close.
- Concurrent logging during close never throws into application threads.
- End-to-end coverage of flush, close, and race conditions.

## Stage 12 — Asynchronous dispatcher

**Status: Complete**

- `AsyncLogPipeline` with bounded `ArrayBlockingQueue`.
- Single daemon worker thread preserves per-pipeline ordering.
- `OverflowPolicy.BLOCK` and `OverflowPolicy.DROP` for queue saturation.
- Dropped-event accounting and stderr reporting.
- Flush waits for queue drain then flushes handlers.
- Close drains remaining work, closes handlers, and joins the worker.
- `LoggerFactory.createAsync` / `createAsyncContext` entry points.
- Unit tests for ordering, drop policy, drain-on-close, and handler isolation.

## Stage 13 — Structured extras

**Status: Complete**

- Parameterized message API with `{}` placeholders on every severity.
- Last-argument `Throwable` extraction from varargs patterns.
- Thread-local `MDC` with immutable snapshots on each `LogEvent`.
- `DefaultLogFormatter` renders non-empty context as `{k=v, ...}`.
- `JsonLogFormatter` emits JSON Lines suitable for aggregators.
- Level-gate skips formatting when the event would be filtered.

## Stage 14 — Runtime control and rolling files

**Status: Complete**

- `LogPipeline.getThreshold` / `setThreshold` with live effect on subsequent events.
- `LoggerContext` exposes threshold control.
- `RollingFileLogHandler` size-based rotation with numbered archives.
- Tests for threshold changes and roll behaviour.

## Stage 15 — Registry, filters, lazy messages

**Status: Complete**

- `LoggerRegistry` / `LoggerContext.getLogger(name)` for shared-pipeline named loggers.
- `LevelFilterHandler` for per-destination minimum levels.
- `Supplier<String>` overloads so expensive messages are skipped when disabled.
- Version bump toward 0.2.0-SNAPSHOT; source and javadoc jars attached on package.

## Stage 16 — Markers, rate limiting, clock, shutdown

**Status: Complete**

- Thread-local `Markers` snapshotted onto `LogEvent`.
- Text and JSON formatters render markers.
- `RateLimitHandler` drops excess events per second window.
- `DefaultLogger` accepts an injectable `Clock` for tests.
- `LoggerContext.registerShutdownHook()` for best-effort JVM exit cleanup.

## Stage 17 — Integration and reliability

**Status: Planned**

- Expanded multi-handler failure matrix.
- Queue saturation stress tests under load.
- JMH performance baselines for sync vs async paths.
- Additional documentation and usage examples.
- Module descriptor / JPMS packaging evaluation.

## Future possibilities

These are not commitments for the initial implementation:

- SQLite persistence adapter.
- Runtime configuration of thresholds and formatters.
- Additional external destinations (syslog, HTTP).
- SLF4J bridge module.
- Marker / key-value structured argument API beyond string formatting.

New features should be justified by actual requirements rather than
introduced pre-emptively.
