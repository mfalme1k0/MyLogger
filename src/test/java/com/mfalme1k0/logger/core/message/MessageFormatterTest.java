package com.mfalme1k0.logger.core.message;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MessageFormatterTest {

    @Test
    void replacesPlaceholdersInOrder() {
        assertEquals("user=42 action=login",
                MessageFormatter.format("user={} action={}", 42, "login"));
    }

    @Test
    void leavesUnusedPlaceholdersWhenArgsMissing() {
        assertEquals("a={} b={}", MessageFormatter.format("a={} b={}", (Object[]) null));
        assertEquals("a=1 b={}", MessageFormatter.format("a={} b={}", 1));
    }

    @Test
    void ignoresExtraArgs() {
        assertEquals("only", MessageFormatter.format("only", 1, 2, 3));
    }

    @Test
    void rendersNullArgsAndNullPattern() {
        assertEquals("null", MessageFormatter.format(null));
        assertEquals("x=null", MessageFormatter.format("x={}", (Object) null));
    }

    @Test
    void supportsEscapedBraces() {
        assertEquals("keep {} value=7", MessageFormatter.format("keep \\{} value={}", 7));
    }
}
