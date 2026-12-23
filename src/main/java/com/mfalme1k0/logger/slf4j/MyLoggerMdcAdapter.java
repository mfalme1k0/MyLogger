package com.mfalme1k0.logger.slf4j;

import com.mfalme1k0.logger.core.context.MDC;
import org.slf4j.spi.MDCAdapter;

import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Bridges SLF4J MDC to MyLogger {@link MDC}.
 */
final class MyLoggerMdcAdapter implements MDCAdapter {

    @Override
    public void put(String key, String val) {
        MDC.put(key, val);
    }

    @Override
    public String get(String key) {
        return MDC.get(key);
    }

    @Override
    public void remove(String key) {
        MDC.remove(key);
    }

    @Override
    public void clear() {
        MDC.clear();
    }

    @Override
    public Map<String, String> getCopyOfContextMap() {
        return new HashMap<>(MDC.getCopyOfContextMap());
    }

    @Override
    public void setContextMap(Map<String, String> contextMap) {
        MDC.setContextMap(contextMap);
    }

    @Override
    public void pushByKey(String key, String value) {
        // Stack values not supported; last write wins.
        put(key, value);
    }

    @Override
    public String popByKey(String key) {
        String value = get(key);
        remove(key);
        return value;
    }

    @Override
    public Deque<String> getCopyOfDequeByKey(String key) {
        return null;
    }

    @Override
    public void clearDequeByKey(String key) {
        remove(key);
    }
}
