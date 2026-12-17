package com.mfalme1k0.logger.spi.formatter;

import com.mfalme1k0.logger.core.event.LogEvent;

//converts log event to textual representation
public interface LogFormatter {

    String format(LogEvent event);
}