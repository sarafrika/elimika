package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** What a must-pass task below its pass mark does to the learner's course result. */
public enum MandatoryTaskFailure {
    /** The course cannot be passed while the task is below its pass mark. */
    BLOCK_COMPLETION("block_completion"),
    /** The task counts as zero in its component; the course result follows the grade. */
    ZERO_TASK("zero_task");

    private final String value;

    MandatoryTaskFailure(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static MandatoryTaskFailure fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (MandatoryTaskFailure rule : values()) {
            if (rule.value.equals(normalized) || rule.name().equalsIgnoreCase(normalized)) {
                return rule;
            }
        }
        throw new IllegalArgumentException("Unknown MandatoryTaskFailure: " + value);
    }
}
