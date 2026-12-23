package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** A required task with no score. */
public enum MissingWorkRule {
    /** Follow the course policy. */
    INHERIT("inherit"),
    /** Hold the result as incomplete. */
    HOLD_INCOMPLETE("hold_incomplete"),
    /** Score zero. */
    SCORE_ZERO("score_zero");

    private final String value;

    MissingWorkRule(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }

    @JsonCreator
    public static MissingWorkRule fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (MissingWorkRule item : values()) {
            if (item.value.equals(normalized) || item.name().equalsIgnoreCase(normalized)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown MissingWorkRule: " + value);
    }
}
