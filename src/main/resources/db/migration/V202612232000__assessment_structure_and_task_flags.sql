-- The assessment studio's Assessment structure and Assessment tasks steps.
--
-- A component carries its own pass mark and whether it must be passed, whether its tasks may be
-- retaken, and how it treats missing required work and optional work with no score (inheriting the
-- course policy unless it says otherwise). A task carries its classification (formative or
-- summative), whether it is required or optional, whether it is final-assessment evidence, whether it
-- may be retaken, whether it is academic-only (gives no competency evidence) or cumulative (also
-- assesses earlier lessons), where it happens and how long it is expected to take.

ALTER TABLE course_assessments
    ADD COLUMN pass_mark_percentage NUMERIC(5, 2),
    ADD COLUMN must_pass            BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN allow_reassessment   BOOLEAN     NOT NULL DEFAULT TRUE,
    ADD COLUMN missing_work         VARCHAR(20) NOT NULL DEFAULT 'INHERIT',
    ADD COLUMN optional_work        VARCHAR(20) NOT NULL DEFAULT 'INHERIT',
    ADD COLUMN can_be_exempted      BOOLEAN     NOT NULL DEFAULT TRUE,
    ADD CONSTRAINT chk_course_assessments_pass_mark
        CHECK (pass_mark_percentage IS NULL OR (pass_mark_percentage >= 0 AND pass_mark_percentage <= 100)),
    ADD CONSTRAINT chk_course_assessments_missing_work CHECK (missing_work IN ('INHERIT', 'HOLD_INCOMPLETE', 'SCORE_ZERO')),
    ADD CONSTRAINT chk_course_assessments_optional_work CHECK (optional_work IN ('INHERIT', 'LEAVE_OUT', 'SCORE_ZERO'));

COMMENT ON COLUMN course_assessments.must_pass IS 'The component must reach its pass mark (its own, else the course''s) or the course result is a mandatory fail.';
COMMENT ON COLUMN course_assessments.missing_work IS 'A required task with no score: INHERIT the policy, HOLD_INCOMPLETE the result, or SCORE_ZERO.';
COMMENT ON COLUMN course_assessments.optional_work IS 'An optional task with no score: INHERIT the policy, LEAVE_OUT of the total, or SCORE_ZERO.';

ALTER TABLE course_assessment_line_items
    ADD COLUMN formative                BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN required                 BOOLEAN     NOT NULL DEFAULT TRUE,
    ADD COLUMN final_assessment         BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN allow_reassessment       BOOLEAN     NOT NULL DEFAULT TRUE,
    ADD COLUMN academic_only            BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN academic_only_reason     TEXT,
    ADD COLUMN cumulative               BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN cumulative_reason        TEXT,
    ADD COLUMN cumulative_outcome_uuids UUID[]      NOT NULL DEFAULT '{}',
    ADD COLUMN delivery_context         VARCHAR(20) NOT NULL DEFAULT 'INDEPENDENT',
    ADD COLUMN expected_minutes         INTEGER,
    ADD CONSTRAINT chk_course_assessment_line_items_delivery CHECK (delivery_context IN ('INDEPENDENT', 'CLASS')),
    ADD CONSTRAINT chk_course_assessment_line_items_minutes CHECK (expected_minutes IS NULL OR (expected_minutes >= 1 AND expected_minutes <= 1440));

COMMENT ON COLUMN course_assessment_line_items.formative IS 'Practice only: no weight in the component and no part in the grade.';
COMMENT ON COLUMN course_assessment_line_items.required IS 'Required to complete the course; an optional task with no score follows the optional-work rule.';
COMMENT ON COLUMN course_assessment_line_items.final_assessment IS 'Every piece of competency evidence the task gives counts as final-assessment evidence.';
COMMENT ON COLUMN course_assessment_line_items.academic_only IS 'Counts for the grade only; the task may carry no competency evidence.';

-- A task's gate: a rating below a criterion's minimum on this task fails it, whatever the score.
ALTER TABLE course_assessment_line_item_scores
    ADD COLUMN criteria_gate_failed BOOLEAN NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN course_assessment_line_item_scores.criteria_gate_failed IS 'A rating fell below a criterion minimum the task sets; the policy says whether the course is held or the task scores zero.';

-- The policy rules the structure refers to.
ALTER TABLE course_assessment_policies
    ADD COLUMN missing_required_task        VARCHAR(20) NOT NULL DEFAULT 'HOLD_INCOMPLETE',
    ADD COLUMN optional_task_without_score  VARCHAR(20) NOT NULL DEFAULT 'LEAVE_OUT',
    ADD COLUMN mandatory_criterion_failure  VARCHAR(20) NOT NULL DEFAULT 'BLOCK_COMPLETION',
    ADD CONSTRAINT chk_course_assessment_policies_missing CHECK (missing_required_task IN ('HOLD_INCOMPLETE', 'SCORE_ZERO')),
    ADD CONSTRAINT chk_course_assessment_policies_optional CHECK (optional_task_without_score IN ('LEAVE_OUT', 'SCORE_ZERO')),
    ADD CONSTRAINT chk_course_assessment_policies_criterion CHECK (mandatory_criterion_failure IN ('BLOCK_COMPLETION', 'ZERO_TASK'));
