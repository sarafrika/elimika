package apps.sarafrika.elimika.tenancy.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** A reviewer's decision on an organisation application or on one of its documents. */
public enum ReviewDecision {
    APPROVE,
    REJECT,
    REQUEST_CHANGES;

    @JsonValue
    public String getValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Case-insensitive; 400 for anything else. */
    @JsonCreator
    public static ReviewDecision fromValue(String value) {
        if (value != null) {
            for (ReviewDecision decision : values()) {
                if (decision.name().equalsIgnoreCase(value.trim())) {
                    return decision;
                }
            }
        }
        throw new IllegalArgumentException("Unknown decision: " + value + ". Allowed: approve, reject, request_changes");
    }
}
