package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

/** A named situation the simulator runs a sample learner through. */
public enum SimulationScenario {
    /** Everything done well. */
    PERFECT("perfect"),
    /** High score, one mandatory criterion missed. */
    MANDATORY_CRITERION("mandatory_criterion"),
    /** A must-pass task is missing. */
    MISSING_TASK("missing_task"),
    /** Low performance ratings throughout. */
    LOW_RATINGS("low_ratings"),
    /** One competency not shown often enough. */
    COMPETENCY_SHORT("competency_short"),
    /** Excused from every session. */
    EXCUSED_ALL("excused_all"),
    /** The last attempt was rejected, so the task has no approved attempt. */
    REJECTED("rejected"),
    /** Failed, then passed on a retake. */
    REASSESSMENT("reassessment");

    private final String value;

    SimulationScenario(String value) {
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
    public static SimulationScenario fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (SimulationScenario item : values()) {
            if (item.value.equals(normalized) || item.name().equalsIgnoreCase(normalized)) {
                return item;
            }
        }
        throw new IllegalArgumentException("Unknown SimulationScenario: " + value);
    }
}
