package com.mfalme1k0.logger.core.message;

/**
 * Formats SLF4J-style {@code {}} placeholders left-to-right.
 * Unused arguments are ignored; missing arguments leave the brace pair intact.
 * A preceding backslash escapes a brace pair: {@code \{} remains literal.
 */
public final class MessageFormatter {

    private MessageFormatter() {
    }

    public static String format(String pattern, Object... args) {
        if (pattern == null) {
            return "null";
        }
        if (args == null || args.length == 0) {
            return pattern;
        }

        StringBuilder result = new StringBuilder(pattern.length() + 16);
        int argIndex = 0;
        int cursor = 0;

        while (cursor < pattern.length()) {
            int brace = pattern.indexOf("{}", cursor);
            if (brace < 0) {
                result.append(pattern, cursor, pattern.length());
                break;
            }

            if (brace > 0 && pattern.charAt(brace - 1) == '\\') {
                result.append(pattern, cursor, brace - 1);
                result.append("{}");
                cursor = brace + 2;
                continue;
            }

            result.append(pattern, cursor, brace);
            if (argIndex < args.length) {
                result.append(stringify(args[argIndex++]));
            } else {
                result.append("{}");
            }
            cursor = brace + 2;
        }

        return result.toString();
    }

    private static String stringify(Object value) {
        if (value == null) {
            return "null";
        }
        try {
            return String.valueOf(value);
        } catch (RuntimeException ex) {
            return "[failed toString(): " + ex.getClass().getSimpleName() + "]";
        }
    }
}
