-- The course assessment policy: the gates and reassessment rules the gradebook enforces beyond the
-- pass mark. One row per course, created on first save; a course without a row uses the defaults,
-- which change nothing. Tasks gain their own pass mark and a "must pass" flag that the policy acts on.

CREATE TABLE course_assessment_policies
(
    id                            BIGSERIAL PRIMARY KEY,
    uuid                          UUID          NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    course_uuid                   UUID          NOT NULL UNIQUE REFERENCES courses (uuid) ON DELETE CASCADE,
    -- Attendance gate: the attendance component's percentage must reach this to pass the course.
    minimum_attendance_percentage NUMERIC(5, 2),
    -- What a must-pass task below its pass mark does: block the course result, or count as zero.
    mandatory_task_failure        VARCHAR(30)   NOT NULL DEFAULT 'BLOCK_COMPLETION',
    -- Reassessment: grade revisions beyond the first are reassessments.
    max_attempts                  INTEGER,
    selected_attempt              VARCHAR(10)   NOT NULL DEFAULT 'LATEST',
    reassessment_cap_percentage   NUMERIC(5, 2) NOT NULL DEFAULT 100.00,
    created_date                  TIMESTAMP     NOT NULL DEFAULT (CURRENT_TIMESTAMP AT TIME ZONE 'UTC'),
    created_by                    VARCHAR(255)  NOT NULL,
    updated_date                  TIMESTAMP,
    updated_by                    VARCHAR(255),
    CONSTRAINT chk_course_assessment_policies_attendance
        CHECK (minimum_attendance_percentage IS NULL
            OR (minimum_attendance_percentage >= 0 AND minimum_attendance_percentage <= 100)),
    CONSTRAINT chk_course_assessment_policies_failure
        CHECK (mandatory_task_failure IN ('BLOCK_COMPLETION', 'ZERO_TASK')),
    CONSTRAINT chk_course_assessment_policies_attempts CHECK (max_attempts IS NULL OR max_attempts >= 1),
    CONSTRAINT chk_course_assessment_policies_selected CHECK (selected_attempt IN ('LATEST', 'BEST')),
    CONSTRAINT chk_course_assessment_policies_cap
        CHECK (reassessment_cap_percentage >= 0 AND reassessment_cap_percentage <= 100)
);

ALTER TABLE course_assessment_line_items
    ADD COLUMN pass_mark_percentage NUMERIC(5, 2),
    ADD COLUMN mandatory_pass       BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT chk_course_assessment_line_items_pass_mark
        CHECK (pass_mark_percentage IS NULL OR (pass_mark_percentage >= 0 AND pass_mark_percentage <= 100));
