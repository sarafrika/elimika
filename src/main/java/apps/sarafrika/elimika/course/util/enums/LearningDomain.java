package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** The kind of learning an outcome describes. */
public enum LearningDomain {
    KNOWLEDGE("knowledge", "Knowledge"),
    PRACTICAL_SKILL("practical_skill", "Practical skill"),
    INTEGRATED_SKILL("integrated_skill", "Integrated skill"),
    PROFESSIONAL_BEHAVIOUR("professional_behaviour", "Professional behaviour");

    private final String value;
    private final String label;

    LearningDomain(String value, String label) {
        this.value = value;
        this.label = label;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return value;
    }

    @JsonCreator
    public static LearningDomain fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        for (LearningDomain domain : values()) {
            if (domain.value.equals(normalized) || domain.name().equalsIgnoreCase(normalized)) {
                return domain;
            }
        }
        throw new IllegalArgumentException("Unknown LearningDomain: " + value);
    }
}
