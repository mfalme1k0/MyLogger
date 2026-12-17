# Roadmap

This roadmap separates completed foundations from planned functionality.
A stage is complete only when its implementation and tests are committed.

## Stage 0 — Project foundation

Status: Complete

- Maven project initialized.
- Java 21 compilation target configured.
- JUnit Jupiter configured.
- Initial package structure established.

## Stage 1 — Severity model

Status: Complete

- Implement `LogLevel`.
- Define TRACE, DEBUG, INFO, WARN, ERROR and OFF.
- Define explicit severity values.
- Implement threshold evaluation.
- Test invalid and disabled levels.

## Stage 2 — Event model

Status: Complete

- Implement immutable `LogEvent` record.
- Define timestamp, level, logger name, message, throwable and thread name.
- Validate required fields.
- Reject OFF as an event level.
- Test value-based equality and validation.

## Stage 3 — Handler SPI

Status: Initial contract implemented

- Define `LogHandler`.
- Define event publication.
- Define default flush and close operations.

Still required:

- Specify and test concrete handler lifecycle behaviour.
- Test publication and failure behaviour in actual handlers.
- Define thread-safety expectations for implementations.

## Stage 4 — Formatter SPI

Status: Initial contract implemented

- Define `LogFormatter`.
- Establish the formatting extension boundary.

Still required:

- Implement a built-in default formatter.
- Test deterministic output.
- Test exception rendering.
- Define and test null handling and thread-safety expectations.

## Stage 5 — Console handler

Status: Planned

- Implement console output.
- Define output stream ownership.
- Define flushing behaviour.
- Test output and lifecycle behaviour.

## Stage 6 — File handler

Status: Planned

- Implement file output.
- Define append and file creation behaviour.
- Define buffering and flushing.
- Test resource closure and I/O failures.

## Stage 7 — Public logger API

Status: Planned

- Define the consumer-facing logger interface.
- Define logger acquisition.
- Support severity-specific logging methods.
- Support optional exceptions.
- Avoid exposing internal pipeline machinery.

## Stage 8 — Synchronous pipeline

Status: Planned

- Connect event creation, threshold filtering and handlers.
- Define multi-handler delivery.
- Isolate individual handler failures.
- Test ordering and delivery behaviour.

## Stage 9 — Asynchronous dispatcher

Status: Planned

- Introduce bounded queueing.
- Define queue saturation and backpressure.
- Preserve ordering according to the selected worker model.
- Isolate delivery failures.
- Test concurrency without timing-dependent sleeps.

## Stage 10 — Lifecycle management

Status: Planned

- Define flush guarantees.
- Define graceful shutdown.
- Close handlers and release resources.
- Test repeated shutdown and publishing after closure.

## Stage 11 — Configuration and assembly

Status: Planned

- Define logger configuration.
- Configure thresholds, handlers and formatters.
- Assemble the logging pipeline.
- Validate invalid or conflicting configurations.

## Stage 12 — Integration and reliability

Status: Planned

- End-to-end tests.
- Multi-handler failure tests.
- Queue saturation tests.
- Shutdown and flushing tests.
- Documentation and usage examples.
- Performance measurement and optimization.

## Future possibilities

These are not part of the initial implementation commitment:

- Structured JSON formatting.
- SQLite persistence adapter.
- Additional external destinations.
- Runtime reconfiguration.
- Performance benchmarks using JMH.

New features should be justified by actual requirements rather than
added pre-emptively.
