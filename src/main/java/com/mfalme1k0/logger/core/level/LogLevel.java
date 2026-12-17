package com.mfalme1k0.logger.core.level;

import java.util.Objects;

public enum LogLevel {

    TRACE(0),
    DEBUG(1),
    INFO(2),
    WARN(3),
    ERROR(4),
    OFF(5);

    private final int severity;

    LogLevel(int severity) {
        this.severity = severity;
    }

    public int severity() {
        return severity;
    }


     //Determines whether an event at the given level passes this threshold.

    public boolean allows(LogLevel eventLevel) {
        Objects.requireNonNull(eventLevel, "eventLevel");

        return this != OFF
                && eventLevel != OFF
                && eventLevel.severity >= this.severity;
    }
}