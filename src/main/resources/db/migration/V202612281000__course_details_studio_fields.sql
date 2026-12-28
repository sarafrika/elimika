-- Course details as in the assessment studio (client feedback of 25 December 2026, item 6; studio phase 7).
-- Descriptive fields a creator records about the course. Nothing yet acts on them: visibility in
-- particular is recorded, not enforced, by the catalogue.
ALTER TABLE courses
    ADD COLUMN course_type             VARCHAR(32),
    ADD COLUMN target_audience         VARCHAR(500),
    ADD COLUMN instructor_requirements TEXT,
    ADD COLUMN certification           VARCHAR(255),
    ADD COLUMN governing_body          VARCHAR(255),
    ADD COLUMN visibility              VARCHAR(16),
    ADD COLUMN licensing_terms         VARCHAR(1000);

ALTER TABLE courses
    ADD CONSTRAINT chk_courses_course_type
        CHECK (course_type IS NULL OR course_type IN ('SHORT_COURSE', 'ACADEMIC', 'VOCATIONAL', 'PROFESSIONAL_DEVELOPMENT')),
    ADD CONSTRAINT chk_courses_visibility
        CHECK (visibility IS NULL OR visibility IN ('PRIVATE', 'UNLISTED', 'PUBLIC'));

COMMENT ON COLUMN courses.course_type IS 'Kind of course: SHORT_COURSE, ACADEMIC, VOCATIONAL or PROFESSIONAL_DEVELOPMENT.';
COMMENT ON COLUMN courses.target_audience IS 'Who the course is for, in the creator''s words.';
COMMENT ON COLUMN courses.instructor_requirements IS 'What an instructor needs to deliver the course, in the creator''s words; structured training requirements live in course_training_requirements.';
COMMENT ON COLUMN courses.certification IS 'The certification the course leads to, e.g. Certificate of completion.';
COMMENT ON COLUMN courses.governing_body IS 'The body that governs or accredits that certification.';
COMMENT ON COLUMN courses.visibility IS 'The creator''s intended visibility: PRIVATE, UNLISTED or PUBLIC. Recorded only; the catalogue does not filter on it yet.';
COMMENT ON COLUMN courses.licensing_terms IS 'Licensing terms for the course content.';
