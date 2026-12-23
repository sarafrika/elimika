-- The assessment studio's Evaluation step: what a criterion shows, how much it counts in its master
-- rubric, the rating it must reach, and which competencies it gives evidence for.
--
-- A criterion's competency links are reusable defaults: when a task picks the criterion, the task
-- starts with one evidence row per linked competency (weight, required, source minimum). The task's
-- own rows stay editable afterwards. Links name course competencies, so a rubric shared by several
-- courses carries one set of links per course.

ALTER TABLE rubric_criteria
    ADD COLUMN observable_evidence  TEXT,
    ADD COLUMN weight_percentage    NUMERIC(5, 2),
    ADD COLUMN minimum_level_order  INTEGER,
    ADD CONSTRAINT chk_rubric_criteria_weight CHECK (weight_percentage IS NULL OR (weight_percentage >= 0 AND weight_percentage <= 100)),
    ADD CONSTRAINT chk_rubric_criteria_minimum CHECK (minimum_level_order IS NULL OR minimum_level_order >= 1);

COMMENT ON COLUMN rubric_criteria.observable_evidence IS 'What a learner visibly does when they meet the criterion.';
COMMENT ON COLUMN rubric_criteria.weight_percentage IS 'The criterion''s grading weight in the master rubric; a task may use its own.';
COMMENT ON COLUMN rubric_criteria.minimum_level_order IS 'The scoring level (by level_order) a rating must reach, or null for no minimum.';

CREATE TABLE rubric_criteria_competency_links
(
    id                 BIGSERIAL PRIMARY KEY,
    uuid               UUID          NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    criteria_uuid      UUID          NOT NULL REFERENCES rubric_criteria (uuid) ON DELETE CASCADE,
    competency_uuid    UUID          NOT NULL REFERENCES course_learning_outcome_competencies (uuid) ON DELETE CASCADE,
    evidence_weight    NUMERIC(6, 2) NOT NULL DEFAULT 1.00,
    required           BOOLEAN       NOT NULL DEFAULT FALSE,
    minimum_percentage NUMERIC(5, 2),
    display_order      INTEGER       NOT NULL DEFAULT 0,
    created_date       TIMESTAMP     NOT NULL DEFAULT (CURRENT_TIMESTAMP AT TIME ZONE 'UTC'),
    created_by         VARCHAR(255)  NOT NULL,
    updated_date       TIMESTAMP,
    updated_by         VARCHAR(255),
    CONSTRAINT uq_rubric_criteria_competency_links UNIQUE (criteria_uuid, competency_uuid),
    CONSTRAINT chk_rubric_criteria_competency_links_weight CHECK (evidence_weight > 0),
    CONSTRAINT chk_rubric_criteria_competency_links_minimum
        CHECK (minimum_percentage IS NULL OR (minimum_percentage >= 0 AND minimum_percentage <= 100))
);

CREATE INDEX idx_rubric_criteria_competency_links_criteria ON rubric_criteria_competency_links (criteria_uuid, display_order);
CREATE INDEX idx_rubric_criteria_competency_links_competency ON rubric_criteria_competency_links (competency_uuid);

COMMENT ON TABLE rubric_criteria_competency_links IS 'A criterion''s default evidence links: the competencies it gives evidence for, copied onto a task when the task picks the criterion.';

-- A task's own copy of the minimum rating, and the evidence rules a task row carries.
ALTER TABLE course_assessment_line_item_criteria
    ADD COLUMN minimum_level_order INTEGER,
    ADD CONSTRAINT chk_course_assessment_line_item_criteria_minimum
        CHECK (minimum_level_order IS NULL OR minimum_level_order >= 1);

ALTER TABLE course_assessment_line_item_evidence
    ADD COLUMN required           BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN minimum_percentage NUMERIC(5, 2),
    ADD CONSTRAINT chk_course_assessment_line_item_evidence_minimum
        CHECK (minimum_percentage IS NULL OR (minimum_percentage >= 0 AND minimum_percentage <= 100));

COMMENT ON COLUMN course_assessment_line_item_evidence.required IS 'The competency cannot be attained unless this source reaches its minimum.';
COMMENT ON COLUMN course_assessment_line_item_evidence.minimum_percentage IS 'The percentage this source must reach to qualify; the competency threshold when null.';
