-- Rubric versions. A rubric that is in use (graded work refers to it, or a published course marks
-- against it) is frozen: its criteria, levels and cells can no longer change, so every learner keeps
-- being graded against what the course promised. Changes go into a new version: a new rubric row in
-- the same family with the next version number; the old row points at it. Courses re-point their
-- master rubric and task mappings to the new version with an explicit upgrade; evaluations already
-- recorded stay on the version they were graded against.

ALTER TABLE assessment_rubrics
    ADD COLUMN family_uuid        UUID    NOT NULL DEFAULT gen_random_uuid(),
    ADD COLUMN version_number     INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN superseded_by_uuid UUID    REFERENCES assessment_rubrics (uuid) ON DELETE SET NULL;

-- Every existing rubric is version 1 of its own family.
UPDATE assessment_rubrics SET family_uuid = uuid;

ALTER TABLE assessment_rubrics
    ADD CONSTRAINT chk_assessment_rubrics_version CHECK (version_number >= 1),
    ADD CONSTRAINT uq_assessment_rubrics_family_version UNIQUE (family_uuid, version_number);

CREATE INDEX idx_assessment_rubrics_family ON assessment_rubrics (family_uuid);
CREATE INDEX idx_assessment_rubrics_superseded_by ON assessment_rubrics (superseded_by_uuid);
