package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** The kind of course, as the studio's Course type: short course, academic, vocational or professional development. */
public enum CourseType {
    SHORT_COURSE("SHORT_COURSE"),
    ACADEMIC("ACADEMIC"),
    VOCATIONAL("VOCATIONAL"),
    PROFESSIONAL_DEVELOPMENT("PROFESSIONAL_DEVELOPMENT");

    private final String value;

    CourseType(String value) {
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
    public static CourseType fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        for (CourseType candidate : values()) {
            if (candidate.value.equals(normalized)) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("Unknown CourseType: " + value);
    }
}
