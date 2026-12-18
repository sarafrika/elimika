-- An assessment component (and a line item overriding it) can attach several rubrics.
-- Every piece of work is marked against all of them; the line item score is the sum of
-- points across the rubrics over the sum of their maximums. Order is the marking order.

ALTER TABLE course_assessments
    ADD COLUMN rubric_uuids UUID[] NOT NULL DEFAULT '{}';

UPDATE course_assessments
SET rubric_uuids = ARRAY[rubric_uuid]
WHERE rubric_uuid IS NOT NULL;

DROP INDEX IF EXISTS idx_course_assessments_rubric_uuid;
ALTER TABLE course_assessments
    DROP COLUMN rubric_uuid;

CREATE INDEX idx_course_assessments_rubric_uuids
    ON course_assessments USING GIN (rubric_uuids);

-- Empty means the line item inherits the component's rubrics; non-empty replaces them.
ALTER TABLE course_assessment_line_items
    ADD COLUMN rubric_uuids UUID[] NOT NULL DEFAULT '{}';

UPDATE course_assessment_line_items
SET rubric_uuids = ARRAY[rubric_uuid]
WHERE rubric_uuid IS NOT NULL;

ALTER TABLE course_assessment_line_items
    DROP COLUMN rubric_uuid;

CREATE INDEX idx_course_assessment_line_items_rubric_uuids
    ON course_assessment_line_items USING GIN (rubric_uuids);

-- One evaluation per rubric for each learner's piece of work.
ALTER TABLE course_assessment_line_item_rubric_evaluations
    DROP CONSTRAINT uq_course_assessment_line_item_rubric_evaluation;

ALTER TABLE course_assessment_line_item_rubric_evaluations
    ADD CONSTRAINT uq_course_assessment_line_item_rubric_evaluation
        UNIQUE (line_item_uuid, enrollment_uuid, rubric_uuid);
