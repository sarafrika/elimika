package apps.sarafrika.elimika.course.util.enums;

import com.fasterxml.jackson.annotation.JsonValue;

/** Where a learner stands on one competency of a course. */
public enum CompetencyAttainmentStatus {
    /** Enough qualifying evidence, at or above the threshold. */
    ATTAINED,
    /** Enough qualifying evidence, below the threshold. */
    NOT_ATTAINED,
    /** Fewer graded tasks than the competency needs, or the final evidence it needs is not graded yet. */
    INSUFFICIENT_EVIDENCE,
    /** No task of the course maps any evidence onto the competency. */
    NO_EVIDENCE_MAPPED;

    @JsonValue
    public String getValue() {
        return name();
    }
}
