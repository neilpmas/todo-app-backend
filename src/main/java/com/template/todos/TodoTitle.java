package com.template.todos;

/**
 * The rule for a todo's title, shared by the Connect layer (which answers
 * {@code invalid_argument}) and {@link TodoService}. The BFF and the web input
 * enforce the same limit.
 */
public final class TodoTitle {

    /** In UTF-16 code units, as both Java and JavaScript count string length. */
    public static final int MAX_LENGTH = 500;

    private TodoTitle() {
    }

    /**
     * Returns the title with surrounding whitespace removed, using exactly the
     * characters JavaScript's {@code String.prototype.trim()} removes, so the BFF
     * and the backend agree on what is blank. ({@link String#strip()} differs on
     * eight code points.)
     *
     * @throws IllegalArgumentException if it is blank, too long, or contains NUL
     *     (which Postgres {@code text} can't store)
     */
    public static String normalize(String title) {
        String trimmed = title == null ? "" : trim(title);
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Title is required");
        }
        if (trimmed.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Title must be at most " + MAX_LENGTH + " characters");
        }
        if (trimmed.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Title contains an invalid character");
        }
        return trimmed;
    }

    static String trim(String s) {
        int start = 0;
        int end = s.length();
        while (start < end && isJsWhitespace(s.charAt(start))) {
            start++;
        }
        while (end > start && isJsWhitespace(s.charAt(end - 1))) {
            end--;
        }
        return s.substring(start, end);
    }

    /** ECMAScript WhiteSpace and LineTerminator: the set {@code trim()} removes. */
    static boolean isJsWhitespace(char c) {
        return switch (c) {
            case '\t', '\n', '\u000B', '\f', '\r', '\u2028', '\u2029', '\uFEFF' -> true;
            default -> Character.getType(c) == Character.SPACE_SEPARATOR;
        };
    }
}
