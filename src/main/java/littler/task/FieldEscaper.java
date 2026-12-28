package littler.task;

/**
 * Escapes user-typed text so that it can be stored safely between the {@code " | "} separators
 * of the save file.
 *
 * <p>A pipe is only mistaken for a separator when it stands alone as a word, as in "buy a | b".
 * Such a pipe is stored with a backslash in front of it ("buy a \| b"). All other text is stored
 * unchanged, so files written before escaping was introduced still load.
 */
public final class FieldEscaper {
    /** Matches a standalone pipe, with any backslashes already in front of it, as group 1. */
    private static final String STANDALONE_PIPE = "(?<![^ ])(\\\\*)\\|(?![^ ])";
    /** Matches a standalone pipe that has at least one backslash in front; group 1 omits one. */
    private static final String ESCAPED_PIPE = "(?<![^ ])\\\\(\\\\*)\\|(?![^ ])";

    private FieldEscaper() {}

    /**
     * Prepares text for the save file by adding one backslash to each standalone pipe.
     *
     * @param text the text as the user typed it
     * @return text that cannot be mistaken for a field separator
     */
    public static String escape(String text) {
        return text.replaceAll(STANDALONE_PIPE, "$1\\\\|");
    }

    /**
     * Reverses {@link #escape(String)}.
     *
     * @param stored the text as read from the save file
     * @return the text as the user typed it
     */
    public static String unescape(String stored) {
        return stored.replaceAll(ESCAPED_PIPE, "$1|");
    }
}
