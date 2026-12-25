-- The assessment studio's Assessment tasks step: a task is a gradebook line item under a lesson that
-- also carries what the learner does. Instructions (HTML) and resources are shown to the learner; the
-- submission type says how the work arrives (an audio or video recording, a document or file, an
-- observation by the instructor, or an online quiz) and decides whether a backing assignment exists.
ALTER TABLE course_assessment_line_items
    ADD COLUMN instructions    TEXT,
    ADD COLUMN submission_type VARCHAR(20),
    ADD COLUMN resources       TEXT,
    ADD CONSTRAINT chk_course_assessment_line_items_submission
        CHECK (submission_type IS NULL OR submission_type IN ('AUDIO', 'VIDEO', 'FILE', 'OBSERVATION', 'QUIZ'));

COMMENT ON COLUMN course_assessment_line_items.instructions IS 'Instructions for the learner (HTML); mirrored onto the backing assignment when there is one.';
COMMENT ON COLUMN course_assessment_line_items.submission_type IS 'How the work arrives: AUDIO, VIDEO, FILE, OBSERVATION or QUIZ.';
