package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** How an attained competency becomes a verified one; never changes a grade or an attainment. */
public enum CompetencyVerificationMode {
    /** The engine verifies scored and approved evidence against the policy. */
    AUTOMATIC("automatic"),
    /** An authorised assessor opens every piece of evidence and confirms attainment. */
    MANUAL("manual"),
    /** The engine calculates attainment; an authorised assessor or moderator confirms it. */
    HYBRID("hybrid");

    private final String value;

    CompetencyVerificationMode(String value) {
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
    public static CompetencyVerificationMode fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (CompetencyVerificationMode item : values()) {
            if (item.value.equals(normalized) || item.name().equalsIgnoreCase(normalized)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown CompetencyVerificationMode: " + value);
    }
}
