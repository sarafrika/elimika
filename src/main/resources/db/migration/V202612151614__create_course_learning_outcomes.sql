-- A course's learning outcomes as rows. Each outcome names the competency it develops (a skill from the
-- taxonomy) and the rubrics that evidence it. The rubrics an assessment component or line item may
-- newly attach are the ones linked here, rather than the whole rubric library.
--
-- courses.objectives stays the learner-facing text: replacing the outcomes rewrites it as a <ul>.

CREATE TABLE course_learning_outcomes
(
    id            BIGSERIAL PRIMARY KEY,
    uuid          UUID         NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    course_uuid   UUID         NOT NULL REFERENCES courses (uuid) ON DELETE CASCADE,
    description   TEXT         NOT NULL,
    -- Required on every write; null only on outcomes backfilled from objectives below.
    skill_uuid    UUID REFERENCES skills (uuid) ON DELETE SET NULL,
    -- Ordered, no foreign key (arrays can't carry one); deleting an attached rubric is refused in code.
    rubric_uuids  UUID[]       NOT NULL DEFAULT '{}',
    display_order INTEGER      NOT NULL DEFAULT 0,
    created_date  TIMESTAMP    NOT NULL DEFAULT (CURRENT_TIMESTAMP AT TIME ZONE 'UTC'),
    created_by    VARCHAR(255) NOT NULL,
    updated_date  TIMESTAMP,
    updated_by    VARCHAR(255),
    CONSTRAINT chk_course_learning_outcomes_description CHECK (BTRIM(description) <> '')
);

CREATE INDEX idx_course_learning_outcomes_course_uuid ON course_learning_outcomes (course_uuid, display_order);
CREATE INDEX idx_course_learning_outcomes_skill_uuid ON course_learning_outcomes (skill_uuid);
CREATE INDEX idx_course_learning_outcomes_rubric_uuids ON course_learning_outcomes USING GIN (rubric_uuids);

-- Backfill: the course editor writes objectives as <ul><li>…</li></ul>; older rows are plain text, one
-- outcome per line. Tags are stripped and the entities the editor escapes are decoded. The pattern
-- opens with a lazy quantifier because PostgreSQL gives a whole regex the greediness of its first one.
WITH items AS (SELECT c.uuid AS course_uuid, m.match[1] AS item, m.ord
               FROM courses c
                        CROSS JOIN LATERAL REGEXP_MATCHES(c.objectives, '<li.*?>(.*?)</li>', 'gi')
                   WITH ORDINALITY AS m(match, ord)
               WHERE c.objectives ~* '<li'
               UNION ALL
               SELECT c.uuid, l.line, l.ord
               FROM courses c
                        CROSS JOIN LATERAL REGEXP_SPLIT_TO_TABLE(
                       REGEXP_REPLACE(c.objectives, '<br\s*/?>|</(p|div|h[1-6])>', E'\n', 'gi'), E'\\r?\\n')
                   WITH ORDINALITY AS l(line, ord)
               WHERE c.objectives IS NOT NULL
                 AND c.objectives !~* '<li'),
     cleaned AS (SELECT course_uuid,
                        ord,
                        BTRIM(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(
                                                                      REGEXP_REPLACE(item, '<[^>]*>', '', 'g'),
                                                                      '&nbsp;', ' '), '&lt;', '<'), '&gt;', '>'),
                                              '&quot;', '"'), '&amp;', '&')) AS description
                 FROM items)
INSERT
INTO course_learning_outcomes (course_uuid, description, display_order, created_by)
SELECT course_uuid, description, ROW_NUMBER() OVER (PARTITION BY course_uuid ORDER BY ord), 'system'
FROM cleaned
WHERE description <> '';
