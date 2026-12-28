-- Lesson plans (studio phase 6): what each lesson teaches against the competencies and outcomes the
-- course assesses, so planned and assessed can be compared lesson by lesson.
ALTER TABLE lessons
    ADD COLUMN planned_competency_uuids UUID[]       NOT NULL DEFAULT '{}',
    ADD COLUMN planned_outcome_uuids    UUID[]       NOT NULL DEFAULT '{}',
    ADD COLUMN outcome_rationale        VARCHAR(1000),
    ADD COLUMN assessment_exempt        BOOLEAN      NOT NULL DEFAULT FALSE,
    ADD COLUMN exemption_reason         VARCHAR(500);

COMMENT ON COLUMN lessons.planned_competency_uuids IS 'Competencies of the course this lesson teaches (course_learning_outcome_competencies.uuid). Planned, not assessed: tasks give the evidence.';
COMMENT ON COLUMN lessons.planned_outcome_uuids IS 'Outcomes this lesson teaches beyond those its planned competencies serve (course_learning_outcomes.uuid).';
COMMENT ON COLUMN lessons.outcome_rationale IS 'Why the lesson plans outcomes beyond its competencies.';
COMMENT ON COLUMN lessons.assessment_exempt IS 'The lesson is deliberately not assessed, so having no task is not a gap.';
COMMENT ON COLUMN lessons.exemption_reason IS 'Why the lesson is not assessed.';
