package com.mfalme1k0.logger.core.pipeline;

/**
 * Behaviour when the asynchronous event queue is full.
 */
public enum OverflowPolicy {

    /**
     * Block the calling thread until space is available or the pipeline
     * is closed. Preserves every accepted event at the cost of caller latency.
     */
    BLOCK,

    /**
     * Drop the event and continue. Reports the drop on stderr. Prefer this
     * when logging must never stall application threads.
     */
    DROP
}
