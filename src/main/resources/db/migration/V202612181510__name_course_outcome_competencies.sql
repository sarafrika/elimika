-- Competencies are the course creator's own: each is named on the course, not picked from the
-- platform skills taxonomy. The name is the identity within an outcome (case-insensitive).
-- skill_uuid stays as an optional link an admin may set later; creators never write it.

ALTER TABLE course_learning_outcome_competencies
    ADD COLUMN name VARCHAR(255);

UPDATE course_learning_outcome_competencies k
SET name = s.name
FROM skills s
WHERE s.uuid = k.skill_uuid;

UPDATE course_learning_outcome_competencies
SET name = 'Competency'
WHERE name IS NULL OR BTRIM(name) = '';

ALTER TABLE course_learning_outcome_competencies
    ALTER COLUMN name SET NOT NULL,
    ALTER COLUMN skill_uuid DROP NOT NULL,
    DROP CONSTRAINT uq_course_learning_outcome_competencies_skill,
    ADD CONSTRAINT chk_course_learning_outcome_competencies_name CHECK (BTRIM(name) <> '');

CREATE UNIQUE INDEX uq_course_learning_outcome_competencies_name
    ON course_learning_outcome_competencies (outcome_uuid, LOWER(name));

COMMENT ON COLUMN course_learning_outcome_competencies.skill_uuid IS
    'Optional link to the platform skills taxonomy, reserved for admins; creators name competencies freely.';
