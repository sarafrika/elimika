-- Several assessment tasks may belong to the same lesson under one component (a lesson can have a
-- quiz and a practical in the same component). Only a per-lesson component grades each lesson through
-- one cell, and the service keeps that rule; the index that forced it on every component goes.
DROP INDEX IF EXISTS uq_course_assessment_line_items_lesson_cell;

CREATE INDEX IF NOT EXISTS idx_course_assessment_line_items_lesson_cell
    ON course_assessment_line_items (course_assessment_uuid, lesson_uuid)
    WHERE lesson_uuid IS NOT NULL;
