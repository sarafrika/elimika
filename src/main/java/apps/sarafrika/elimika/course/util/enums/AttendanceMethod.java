package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** How sessions turn into an attendance score. */
public enum AttendanceMethod {
    /** Each session weighs its length in minutes. */
    MINUTES("minutes"),
    /** Every session counts alike. */
    SESSIONS("sessions");

    private final String value;

    AttendanceMethod(String value) {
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
    public static AttendanceMethod fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (AttendanceMethod item : values()) {
            if (item.value.equals(normalized) || item.name().equalsIgnoreCase(normalized)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown AttendanceMethod: " + value);
    }
}
