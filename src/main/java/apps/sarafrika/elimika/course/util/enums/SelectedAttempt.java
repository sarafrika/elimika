package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** Which of a learner's attempts at a task stands as its score. */
public enum SelectedAttempt {
    LATEST("latest"),
    BEST("best");

    private final String value;

    SelectedAttempt(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static SelectedAttempt fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (SelectedAttempt rule : values()) {
            if (rule.value.equals(normalized) || rule.name().equalsIgnoreCase(normalized)) {
                return rule;
            }
        }
        throw new IllegalArgumentException("Unknown SelectedAttempt: " + value);
    }
}
