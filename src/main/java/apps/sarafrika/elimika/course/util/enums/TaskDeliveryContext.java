package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** Where a task happens. */
public enum TaskDeliveryContext {
    /** The learner submits in their own time. */
    INDEPENDENT("independent"),
    /** Happens in a planned class session. */
    CLASS("class");

    private final String value;

    TaskDeliveryContext(String value) {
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
    public static TaskDeliveryContext fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (TaskDeliveryContext item : values()) {
            if (item.value.equals(normalized) || item.name().equalsIgnoreCase(normalized)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown TaskDeliveryContext: " + value);
    }
}
