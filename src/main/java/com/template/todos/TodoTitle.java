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
     * Returns the title with surrounding whitespace removed.
     *
     * @throws IllegalArgumentException if it is blank, too long, or contains NUL
     *     (which Postgres {@code text} can't store)
     */
    public static String normalize(String title) {
        String trimmed = title == null ? "" : title.strip();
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
}
