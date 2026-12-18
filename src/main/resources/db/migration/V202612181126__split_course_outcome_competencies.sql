-- An outcome develops several competencies, and each competency names the rubrics that evidence it:
-- course -> learning outcomes -> competencies -> rubrics -> ratings. The rubrics linked across a
-- course's outcomes are its master rubric, the only ones its assessment components may newly attach.
--
-- course_learning_outcomes.skill_uuid and rubric_uuids move into rows here: an outcome that had a
-- competency becomes one competency row carrying the outcome's rubrics. Outcomes backfilled from the
-- objectives text (no skill) get no row and must be given a competency before they are saved again.

CREATE TABLE course_learning_outcome_competencies
(
    id            BIGSERIAL PRIMARY KEY,
    uuid          UUID         NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    outcome_uuid  UUID         NOT NULL REFERENCES course_learning_outcomes (uuid) ON DELETE CASCADE,
    skill_uuid    UUID         NOT NULL REFERENCES skills (uuid) ON DELETE CASCADE,
    -- Ordered, no foreign key (arrays can't carry one); deleting an attached rubric is refused in code.
    rubric_uuids  UUID[]       NOT NULL DEFAULT '{}',
    display_order INTEGER      NOT NULL DEFAULT 0,
    created_date  TIMESTAMP    NOT NULL DEFAULT (CURRENT_TIMESTAMP AT TIME ZONE 'UTC'),
    created_by    VARCHAR(255) NOT NULL,
    updated_date  TIMESTAMP,
    updated_by    VARCHAR(255),
    CONSTRAINT uq_course_learning_outcome_competencies_skill UNIQUE (outcome_uuid, skill_uuid)
);

CREATE INDEX idx_course_learning_outcome_competencies_outcome
    ON course_learning_outcome_competencies (outcome_uuid, display_order);
CREATE INDEX idx_course_learning_outcome_competencies_skill
    ON course_learning_outcome_competencies (skill_uuid);
CREATE INDEX idx_course_learning_outcome_competencies_rubrics
    ON course_learning_outcome_competencies USING GIN (rubric_uuids);

INSERT INTO course_learning_outcome_competencies (outcome_uuid, skill_uuid, rubric_uuids, display_order, created_by)
SELECT uuid, skill_uuid, rubric_uuids, 1, 'system'
FROM course_learning_outcomes
WHERE skill_uuid IS NOT NULL;

-- Their indexes go with the columns.
ALTER TABLE course_learning_outcomes
    DROP COLUMN skill_uuid,
    DROP COLUMN rubric_uuids;
