package littler.task.attribute;

/**
 * Represents a task's priority level, along with the input keywords used to select it.
 */
public enum PriorityLevel {
    LOW("low"),
    MEDIUM("medium"),
    HIGH("high");

    private static final String STORAGE_PREFIX = "PRIORITY:";

    private final String keyword;

    PriorityLevel(String keyword) {
        this.keyword = keyword;
    }

    public String getKeyword() {
        return keyword;
    }

    /**
     * Matches a user-typed keyword to its corresponding PriorityLevel.
     *
     * @param input the raw text typed by the user
     * @return the matching PriorityLevel, or null if no level matches
     */
    public static PriorityLevel fromInput(String input) {
        String normalized = input.trim().toLowerCase();
        for (PriorityLevel level : values()) {
            if (level.keyword.equals(normalized)) {
                return level;
            }
        }
        return null;
    }

    public static boolean isPriorityField(String field) {
        return field.startsWith(STORAGE_PREFIX);
    }

    public static String toStorageField(PriorityLevel level) {
        return STORAGE_PREFIX + level.name();
    }

    /**
     * Converts a storage-format priority field back to its PriorityLevel.
     *
     * @param field the storage-format field, e.g. "PRIORITY:HIGH"
     * @return the matching PriorityLevel, or null if the level is not recognized
     */
    public static PriorityLevel fromStorageField(String field) {
        return fromInput(field.substring(STORAGE_PREFIX.length()));
    }
}
