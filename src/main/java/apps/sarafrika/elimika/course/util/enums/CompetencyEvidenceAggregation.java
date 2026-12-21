package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** How a competency's evidence from several tasks becomes one score. */
public enum CompetencyEvidenceAggregation {
    /** Each piece of evidence counts by its evidence weight. */
    WEIGHTED("weighted"),
    /** Every piece of evidence counts equally. */
    MEAN("mean"),
    /** Only the most recently graded evidence counts. */
    LATEST("latest");

    private final String value;

    CompetencyEvidenceAggregation(String value) {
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
    public static CompetencyEvidenceAggregation fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (CompetencyEvidenceAggregation aggregation : values()) {
            if (aggregation.value.equals(normalized) || aggregation.name().equalsIgnoreCase(normalized)) {
                return aggregation;
            }
        }
        throw new IllegalArgumentException("Unknown CompetencyEvidenceAggregation: " + value);
    }
}
