package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** How a task's work arrives. */
public enum TaskSubmissionType {
    AUDIO("audio", "Audio recording"),
    VIDEO("video", "Video recording"),
    FILE("file", "Document or file"),
    OBSERVATION("observation", "Observed by instructor"),
    QUIZ("quiz", "Online quiz");

    private final String value;
    private final String label;

    TaskSubmissionType(String value, String label) {
        this.value = value;
        this.label = label;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    /** The backing assignment's submission type, or null when no assignment holds the work. */
    public String assignmentSubmissionType() {
        return switch (this) {
            case AUDIO -> "AUDIO";
            case VIDEO -> "VIDEO";
            case FILE -> "DOCUMENT";
            case OBSERVATION, QUIZ -> null;
        };
    }

    @Override
    public String toString() {
        return value;
    }

    @JsonCreator
    public static TaskSubmissionType fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (TaskSubmissionType item : values()) {
            if (item.value.equals(normalized) || item.name().equalsIgnoreCase(normalized)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown TaskSubmissionType: " + value);
    }
}
