-- Backfill a criterion's competency links for data older than the links table (V202612231500),
-- which was created empty. Without links the Evaluation step shows every criterion as "Not linked"
-- and a task that picks a criterion starts with no evidence rows.
--
-- Two sources, in order of fidelity, both idempotent:
--   1. Task evidence rows that already name the criterion: the pairing is proven in use, and the
--      earliest row's weight, requirement and minimum become the reusable default.
--   2. A competency's own rubrics (rubric_uuids): every criterion of a rubric that a competency
--      names gives evidence for that competency, with the default weight.

INSERT INTO rubric_criteria_competency_links
    (criteria_uuid, competency_uuid, evidence_weight, required, minimum_percentage, display_order, created_by)
SELECT DISTINCT ON (e.criteria_uuid, e.competency_uuid)
       e.criteria_uuid, e.competency_uuid,
       COALESCE(e.evidence_weight, 1.00), COALESCE(e.required, FALSE), e.minimum_percentage,
       COALESCE(e.display_order, 0), 'migration:links-backfill'
FROM course_assessment_line_item_evidence e
         JOIN rubric_criteria c ON c.uuid = e.criteria_uuid
         JOIN course_learning_outcome_competencies k ON k.uuid = e.competency_uuid
WHERE e.criteria_uuid IS NOT NULL
ORDER BY e.criteria_uuid, e.competency_uuid, e.display_order NULLS LAST, e.id
ON CONFLICT (criteria_uuid, competency_uuid) DO NOTHING;

INSERT INTO rubric_criteria_competency_links
    (criteria_uuid, competency_uuid, evidence_weight, required, minimum_percentage, display_order, created_by)
SELECT c.uuid, k.uuid, 1.00, FALSE, NULL, COALESCE(c.display_order, 0), 'migration:links-backfill'
FROM course_learning_outcome_competencies k
         CROSS JOIN LATERAL unnest(k.rubric_uuids) AS r(rubric_uuid)
         JOIN rubric_criteria c ON c.rubric_uuid = r.rubric_uuid
ON CONFLICT (criteria_uuid, competency_uuid) DO NOTHING;
