-- Competency attainment: each competency carries the rules that decide when a learner has attained
-- it, and each assessment task maps the evidence it produces (a rubric criterion, or the task's own
-- mark) onto the competencies it develops. Academic weights and competency evidence stay independent.

ALTER TABLE course_learning_outcome_competencies
    ADD COLUMN attainment_threshold_percentage NUMERIC(5, 2) NOT NULL DEFAULT 70.00,
    ADD COLUMN minimum_qualifying_tasks        INTEGER       NOT NULL DEFAULT 1,
    ADD COLUMN evidence_aggregation            VARCHAR(20)   NOT NULL DEFAULT 'WEIGHTED',
    ADD COLUMN required_for_completion         BOOLEAN       NOT NULL DEFAULT TRUE,
    ADD COLUMN final_evidence_required         BOOLEAN       NOT NULL DEFAULT FALSE,
    ADD COLUMN wallet_eligible                 BOOLEAN       NOT NULL DEFAULT TRUE,
    ADD CONSTRAINT chk_course_learning_outcome_competencies_threshold
        CHECK (attainment_threshold_percentage >= 0 AND attainment_threshold_percentage <= 100),
    ADD CONSTRAINT chk_course_learning_outcome_competencies_min_tasks
        CHECK (minimum_qualifying_tasks >= 1),
    ADD CONSTRAINT chk_course_learning_outcome_competencies_aggregation
        CHECK (evidence_aggregation IN ('WEIGHTED', 'MEAN', 'LATEST'));

CREATE TABLE course_assessment_line_item_evidence
(
    id              BIGSERIAL PRIMARY KEY,
    uuid            UUID          NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    line_item_uuid  UUID          NOT NULL REFERENCES course_assessment_line_items (uuid) ON DELETE CASCADE,
    competency_uuid UUID          NOT NULL REFERENCES course_learning_outcome_competencies (uuid) ON DELETE CASCADE,
    -- The source: one criterion of the task's rubrics, or, when both are null, the task's own mark.
    rubric_uuid     UUID          REFERENCES assessment_rubrics (uuid) ON DELETE CASCADE,
    criteria_uuid   UUID          REFERENCES rubric_criteria (uuid) ON DELETE CASCADE,
    evidence_weight NUMERIC(6, 2) NOT NULL DEFAULT 1.00,
    counts_as_final BOOLEAN       NOT NULL DEFAULT FALSE,
    display_order   INTEGER       NOT NULL DEFAULT 0,
    created_date    TIMESTAMP     NOT NULL DEFAULT (CURRENT_TIMESTAMP AT TIME ZONE 'UTC'),
    created_by      VARCHAR(255)  NOT NULL,
    updated_date    TIMESTAMP,
    updated_by      VARCHAR(255),
    CONSTRAINT uq_course_assessment_line_item_evidence
        UNIQUE NULLS NOT DISTINCT (line_item_uuid, competency_uuid, criteria_uuid),
    CONSTRAINT chk_course_assessment_line_item_evidence_source
        CHECK ((rubric_uuid IS NULL) = (criteria_uuid IS NULL)),
    CONSTRAINT chk_course_assessment_line_item_evidence_weight CHECK (evidence_weight > 0)
);

CREATE INDEX idx_course_assessment_line_item_evidence_item
    ON course_assessment_line_item_evidence (line_item_uuid, display_order);
CREATE INDEX idx_course_assessment_line_item_evidence_competency
    ON course_assessment_line_item_evidence (competency_uuid);
