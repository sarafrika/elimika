package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** A learner excused from every session. */
public enum AllExcusedRule {
    /** Attendance is left out of the course score. */
    LEAVE_OUT("leave_out"),
    /** The result is held as incomplete. */
    HOLD_INCOMPLETE("hold_incomplete");

    private final String value;

    AllExcusedRule(String value) {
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
    public static AllExcusedRule fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (AllExcusedRule item : values()) {
            if (item.value.equals(normalized) || item.name().equalsIgnoreCase(normalized)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown AllExcusedRule: " + value);
    }
}
