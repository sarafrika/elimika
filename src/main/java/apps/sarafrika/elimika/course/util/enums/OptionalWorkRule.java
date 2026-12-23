package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** An optional task with no score. */
public enum OptionalWorkRule {
    /** Follow the course policy. */
    INHERIT("inherit"),
    /** Leave it out of the total. */
    LEAVE_OUT("leave_out"),
    /** Score zero. */
    SCORE_ZERO("score_zero");

    private final String value;

    OptionalWorkRule(String value) {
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
    public static OptionalWorkRule fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (OptionalWorkRule item : values()) {
            if (item.value.equals(normalized) || item.name().equalsIgnoreCase(normalized)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown OptionalWorkRule: " + value);
    }
}
