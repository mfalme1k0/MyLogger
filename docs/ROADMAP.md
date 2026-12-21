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
- Test publication, flushing, closure and invalid lifecycle operations.
- Introduce `LogFileException` for I/O failures.

## Stage 7 — Public logger API

**Status: Complete**

- Define the consumer-facing `Logger` interface.
- Support severity-specific logging methods.
- Support optional exceptions.
- Keep handler and pipeline details out of the interface.

## Stage 8 — Synchronous pipeline

**Status: Complete**

- Implement `SynchronousLogPipeline`.
- Apply configured severity thresholds.
- Dispatch accepted events to multiple handlers.
- Preserve configured handler order.
- Reject null configuration and events.
- Support concurrent publication and handler-registry mutation.
- Use stable handler snapshots during publication.
- Isolate handler failures from the caller and from other handlers.

## Stage 9 — Default logger

**Status: Complete**

- Implement `DefaultLogger`.
- Capture event timestamps.
- Capture calling thread names.
- Construct `LogEvent` instances.
- Delegate event delivery to the synchronous pipeline.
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

- Define explicit ownership: handlers registered with a context are
  closed by it; removed handlers return to the caller.
- Implement `LoggerContext.flush()`.
- Implement idempotent `LoggerContext.close()`.
- Isolate handler flush and close failures.
- Define behaviour for logging and registration after shutdown.
- Test repeated shutdown, publication after closure and closing while
  other threads are logging.

`LoggerFactory.create()` has no context; its handlers stay caller-owned.

## Stage 12 — Asynchronous dispatcher

**Status: Planned**

- Introduce bounded queueing.
- Define queue saturation and backpressure.
- Preserve ordering according to the selected worker model.
- Define asynchronous handler failure behaviour.
- Define flush and shutdown guarantees.
- Test concurrency without timing-dependent sleeps.

The intended starting point is a bounded queue with a single worker.
This remains a design direction until implementation and tests validate
it.

## Stage 13 — Integration and reliability

**Status: Planned**

- End-to-end tests.
- Multi-handler failure tests.
- Queue saturation tests.
- Shutdown and flushing tests.
- Thread-safety verification.
- Documentation and usage examples.
- Performance measurement and optimization.

## Future possibilities

These are not commitments for the initial implementation:

- Structured JSON formatting.
- SQLite persistence adapter.
- Additional external destinations.
- Runtime configuration of thresholds and formatters.
- JMH performance benchmarks.

New features should be justified by actual requirements rather than
introduced pre-emptively.
EOF