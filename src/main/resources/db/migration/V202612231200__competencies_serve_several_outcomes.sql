-- The assessment studio model for outcomes and competencies.
--
-- An outcome is the course promise: a statement, the learning domain it sits in, the conditions under
-- which it is shown and the performance standard that says what good looks like. Each carries a code
-- (CLO-01, CLO-02, ...) given once and never reused within the course.
--
-- A competency is the skill evidence is collected for. It belongs to the course, not to one outcome:
-- one competency can serve several outcomes and one outcome can need several competencies. Rows
-- that were the same competency under different outcomes (same course, same name) are merged here,
-- their outcomes and rubrics united and their evidence rows re-pointed. Each competency carries a
-- code (CMP-01, ...), a description and a level.

-- ---------------------------------------------------------------- outcomes
ALTER TABLE course_learning_outcomes
    ADD COLUMN code                 VARCHAR(20),
    ADD COLUMN learning_domain      VARCHAR(30),
    ADD COLUMN conditions           TEXT,
    ADD COLUMN performance_standard TEXT,
    ADD CONSTRAINT chk_course_learning_outcomes_domain
        CHECK (learning_domain IS NULL OR
               learning_domain IN ('KNOWLEDGE', 'PRACTICAL_SKILL', 'INTEGRATED_SKILL', 'PROFESSIONAL_BEHAVIOUR'));

UPDATE course_learning_outcomes o
SET code = 'CLO-' || LPAD(n.rn::TEXT, 2, '0')
FROM (SELECT uuid, ROW_NUMBER() OVER (PARTITION BY course_uuid ORDER BY display_order, id) AS rn
      FROM course_learning_outcomes) n
WHERE n.uuid = o.uuid;

ALTER TABLE course_learning_outcomes
    ALTER COLUMN code SET NOT NULL;

CREATE UNIQUE INDEX uq_course_learning_outcomes_code ON course_learning_outcomes (course_uuid, code);

COMMENT ON COLUMN course_learning_outcomes.code IS 'CLO-nn, given once per course and never reused.';
COMMENT ON COLUMN course_learning_outcomes.learning_domain IS 'KNOWLEDGE, PRACTICAL_SKILL, INTEGRATED_SKILL or PROFESSIONAL_BEHAVIOUR.';
COMMENT ON COLUMN course_learning_outcomes.conditions IS 'Under what conditions the outcome is shown, e.g. "Unseen score, 60 seconds of preparation".';
COMMENT ON COLUMN course_learning_outcomes.performance_standard IS 'The measurable standard of good performance.';

-- ------------------------------------------------------------ competencies
ALTER TABLE course_learning_outcome_competencies
    ADD COLUMN course_uuid   UUID REFERENCES courses (uuid) ON DELETE CASCADE,
    ADD COLUMN outcome_uuids UUID[] NOT NULL DEFAULT '{}',
    ADD COLUMN code          VARCHAR(20),
    ADD COLUMN description   TEXT,
    ADD COLUMN level         VARCHAR(50);

UPDATE course_learning_outcome_competencies k
SET course_uuid   = o.course_uuid,
    outcome_uuids = ARRAY [k.outcome_uuid]
FROM course_learning_outcomes o
WHERE o.uuid = k.outcome_uuid;

-- Merge rows that are one competency under several outcomes: the first row (lowest id) is kept.
CREATE TEMP TABLE merged_competencies AS
SELECT k.uuid,
       k.id,
       k.course_uuid,
       LOWER(BTRIM(k.name))                                                                      AS key,
       FIRST_VALUE(k.uuid) OVER (PARTITION BY k.course_uuid, LOWER(BTRIM(k.name)) ORDER BY k.id) AS keep_uuid,
       ROW_NUMBER() OVER (PARTITION BY k.course_uuid, LOWER(BTRIM(k.name)) ORDER BY k.id)        AS rn
FROM course_learning_outcome_competencies k;

-- The kept row takes every outcome of the group, in outcome order, and every rubric, its own first.
UPDATE course_learning_outcome_competencies k
SET outcome_uuids = ARRAY(SELECT o.uuid
                          FROM merged_competencies m
                                   JOIN course_learning_outcome_competencies d ON d.uuid = m.uuid
                                   CROSS JOIN LATERAL UNNEST(d.outcome_uuids) AS x(outcome_uuid)
                                   JOIN course_learning_outcomes o ON o.uuid = x.outcome_uuid
                          WHERE m.keep_uuid = k.uuid
                          GROUP BY o.uuid, o.display_order, o.id
                          ORDER BY o.display_order, o.id),
    rubric_uuids  = ARRAY(SELECT r.rubric_uuid
                          FROM merged_competencies m
                                   JOIN course_learning_outcome_competencies d ON d.uuid = m.uuid
                                   CROSS JOIN LATERAL UNNEST(d.rubric_uuids) WITH ORDINALITY AS r(rubric_uuid, ord)
                          WHERE m.keep_uuid = k.uuid
                          GROUP BY r.rubric_uuid
                          ORDER BY MIN(m.rn), MIN(r.ord))
WHERE k.uuid IN (SELECT keep_uuid FROM merged_competencies WHERE rn > 1);

-- Evidence rows of a merged duplicate move to the kept row; one that the kept row already has goes.
DELETE
FROM course_assessment_line_item_evidence e
    USING merged_competencies m
WHERE m.rn > 1
  AND e.competency_uuid = m.uuid
  AND EXISTS (SELECT 1
              FROM course_assessment_line_item_evidence x
              WHERE x.line_item_uuid = e.line_item_uuid
                AND x.competency_uuid = m.keep_uuid
                AND x.criteria_uuid IS NOT DISTINCT FROM e.criteria_uuid);

UPDATE course_assessment_line_item_evidence e
SET competency_uuid = m.keep_uuid
FROM merged_competencies m
WHERE m.rn > 1
  AND e.competency_uuid = m.uuid;

DELETE
FROM course_learning_outcome_competencies
WHERE uuid IN (SELECT uuid FROM merged_competencies WHERE rn > 1);

DROP TABLE merged_competencies;

UPDATE course_learning_outcome_competencies k
SET code = 'CMP-' || LPAD(n.rn::TEXT, 2, '0')
FROM (SELECT k.uuid,
             ROW_NUMBER() OVER (PARTITION BY k.course_uuid ORDER BY o.display_order, o.id, k.display_order, k.id) AS rn
      FROM course_learning_outcome_competencies k
               LEFT JOIN course_learning_outcomes o ON o.uuid = k.outcome_uuids[1]) n
WHERE n.uuid = k.uuid;

DROP INDEX IF EXISTS uq_course_learning_outcome_competencies_name;
DROP INDEX IF EXISTS idx_course_learning_outcome_competencies_outcome;

ALTER TABLE course_learning_outcome_competencies
    DROP COLUMN outcome_uuid,
    ALTER COLUMN course_uuid SET NOT NULL,
    ALTER COLUMN code SET NOT NULL;

CREATE UNIQUE INDEX uq_course_learning_outcome_competencies_name
    ON course_learning_outcome_competencies (course_uuid, LOWER(name));
CREATE UNIQUE INDEX uq_course_learning_outcome_competencies_code
    ON course_learning_outcome_competencies (course_uuid, code);
CREATE INDEX idx_course_learning_outcome_competencies_course
    ON course_learning_outcome_competencies (course_uuid, display_order);
CREATE INDEX idx_course_learning_outcome_competencies_outcomes
    ON course_learning_outcome_competencies USING GIN (outcome_uuids);

COMMENT ON COLUMN course_learning_outcome_competencies.course_uuid IS 'The course the competency belongs to; it may serve several of its outcomes.';
COMMENT ON COLUMN course_learning_outcome_competencies.outcome_uuids IS 'The outcomes this competency contributes to, in order. No foreign key (arrays cannot carry one); an outcome removed in code drops itself here.';
COMMENT ON COLUMN course_learning_outcome_competencies.code IS 'CMP-nn, given once per course and never reused.';
COMMENT ON COLUMN course_learning_outcome_competencies.level IS 'Free text, e.g. Foundation, Intermediate.';
