-- The gradebook line item is where a task's rubrics are set (the Grading panel). Screens that read
-- the assignment or quiz itself (assignment grading, previews) use its own rubric_uuid, which was
-- left empty when the task was set up through the gradebook. The service now mirrors the task's
-- first effective rubric onto it; this backfills tasks set up before that.

UPDATE assignments a
SET rubric_uuid = src.rubric_uuid
FROM (
    SELECT li.assignment_uuid, COALESCE(li.rubric_uuids[1], ca.rubric_uuids[1]) AS rubric_uuid
    FROM course_assessment_line_items li
    JOIN course_assessments ca ON ca.uuid = li.course_assessment_uuid
    WHERE li.assignment_uuid IS NOT NULL
) src
WHERE a.uuid = src.assignment_uuid
  AND a.rubric_uuid IS NULL
  AND src.rubric_uuid IS NOT NULL;

UPDATE quizzes q
SET rubric_uuid = src.rubric_uuid
FROM (
    SELECT li.quiz_uuid, COALESCE(li.rubric_uuids[1], ca.rubric_uuids[1]) AS rubric_uuid
    FROM course_assessment_line_items li
    JOIN course_assessments ca ON ca.uuid = li.course_assessment_uuid
    WHERE li.quiz_uuid IS NOT NULL
) src
WHERE q.uuid = src.quiz_uuid
  AND q.rubric_uuid IS NULL
  AND src.rubric_uuid IS NOT NULL;
