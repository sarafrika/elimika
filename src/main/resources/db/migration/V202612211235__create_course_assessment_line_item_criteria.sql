-- Task-specific rubrics: an assessment task (gradebook line item) may pick the criteria it is marked
-- on from its rubrics and give each its own weight, instead of taking every criterion equally.
-- Rows for a line item are its selection; weights are percentages of the task and add up to 100.
-- A task with no rows keeps the whole-rubric rule: every criterion of every rubric, equally weighted.

CREATE TABLE course_assessment_line_item_criteria
(
    id                BIGSERIAL PRIMARY KEY,
    uuid              UUID          NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    line_item_uuid    UUID          NOT NULL REFERENCES course_assessment_line_items (uuid) ON DELETE CASCADE,
    rubric_uuid       UUID          NOT NULL REFERENCES assessment_rubrics (uuid) ON DELETE CASCADE,
    criteria_uuid     UUID          NOT NULL REFERENCES rubric_criteria (uuid) ON DELETE CASCADE,
    weight_percentage NUMERIC(5, 2) NOT NULL,
    display_order     INTEGER       NOT NULL DEFAULT 0,
    created_date      TIMESTAMP     NOT NULL DEFAULT (CURRENT_TIMESTAMP AT TIME ZONE 'UTC'),
    created_by        VARCHAR(255)  NOT NULL,
    updated_date      TIMESTAMP,
    updated_by        VARCHAR(255),
    CONSTRAINT uq_course_assessment_line_item_criteria UNIQUE (line_item_uuid, criteria_uuid),
    CONSTRAINT chk_course_assessment_line_item_criteria_weight
        CHECK (weight_percentage > 0 AND weight_percentage <= 100)
);

CREATE INDEX idx_course_assessment_line_item_criteria_item
    ON course_assessment_line_item_criteria (line_item_uuid, display_order);
CREATE INDEX idx_course_assessment_line_item_criteria_criteria
    ON course_assessment_line_item_criteria (criteria_uuid);
