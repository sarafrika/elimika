-- The assessment studio's full Policy step.
--
-- Grading: scores are rounded to the policy's decimal places and a submission after a task's due
-- date loses late-penalty points. Attendance: a session counts by minutes attended or as one of
-- equal sessions, a late arrival earns the late credit, and a learner excused from every session
-- has attendance left out or the result held. Exceptions, verification, the effective date, the
-- wallet rule and the certificate wording are recorded here and read by the preview and the
-- certificate issuer.

ALTER TABLE course_assessment_policies
    ADD COLUMN decimal_places                 INTEGER       NOT NULL DEFAULT 2,
    ADD COLUMN late_penalty_points            NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN attendance_method              VARCHAR(10)   NOT NULL DEFAULT 'SESSIONS',
    ADD COLUMN late_credit_percentage         NUMERIC(5, 2) NOT NULL DEFAULT 50.00,
    ADD COLUMN all_excused                    VARCHAR(20)   NOT NULL DEFAULT 'LEAVE_OUT',
    ADD COLUMN allow_exemption                BOOLEAN       NOT NULL DEFAULT TRUE,
    ADD COLUMN verification_mode              VARCHAR(10)   NOT NULL DEFAULT 'AUTOMATIC',
    ADD COLUMN effective_from                 DATE,
    ADD COLUMN wallet_requires_pass           BOOLEAN       NOT NULL DEFAULT FALSE,
    ADD COLUMN certificate_enabled            BOOLEAN       NOT NULL DEFAULT TRUE,
    ADD COLUMN certificate_title              VARCHAR(70),
    ADD COLUMN certificate_statement          VARCHAR(160),
    ADD COLUMN certificate_signatory_name     VARCHAR(70),
    ADD COLUMN certificate_signatory_role     VARCHAR(70),
    ADD COLUMN certificate_lists_competencies BOOLEAN       NOT NULL DEFAULT TRUE,
    ADD CONSTRAINT chk_course_assessment_policies_decimals CHECK (decimal_places >= 0 AND decimal_places <= 2),
    ADD CONSTRAINT chk_course_assessment_policies_late_penalty CHECK (late_penalty_points >= 0 AND late_penalty_points <= 100),
    ADD CONSTRAINT chk_course_assessment_policies_attendance_method CHECK (attendance_method IN ('MINUTES', 'SESSIONS')),
    ADD CONSTRAINT chk_course_assessment_policies_late_credit CHECK (late_credit_percentage >= 0 AND late_credit_percentage <= 100),
    ADD CONSTRAINT chk_course_assessment_policies_all_excused CHECK (all_excused IN ('LEAVE_OUT', 'HOLD_INCOMPLETE')),
    ADD CONSTRAINT chk_course_assessment_policies_verification CHECK (verification_mode IN ('AUTOMATIC', 'MANUAL', 'HYBRID'));

COMMENT ON COLUMN course_assessment_policies.decimal_places IS 'The final grade is rounded to this many decimal places (0 to 2).';
COMMENT ON COLUMN course_assessment_policies.late_penalty_points IS 'Percentage points taken off a task submitted after its due date; 0 for none.';
COMMENT ON COLUMN course_assessment_policies.attendance_method IS 'MINUTES weighs each session by its length; SESSIONS counts every session alike.';
COMMENT ON COLUMN course_assessment_policies.late_credit_percentage IS 'Credit for a session the learner arrived late to, when no minutes are recorded.';
COMMENT ON COLUMN course_assessment_policies.all_excused IS 'A learner excused from every session: LEAVE_OUT attendance, or HOLD_INCOMPLETE the result.';
COMMENT ON COLUMN course_assessment_policies.verification_mode IS 'How an attained competency becomes a verified one: AUTOMATIC, MANUAL or HYBRID.';
COMMENT ON COLUMN course_assessment_policies.certificate_enabled IS 'Whether a passing result earns a course certificate.';

-- A score remembers when the work was submitted and whether late points came off it.
ALTER TABLE course_assessment_line_item_scores
    ADD COLUMN submitted_at        TIMESTAMP,
    ADD COLUMN late                BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN late_penalty_points NUMERIC(5, 2);

COMMENT ON COLUMN course_assessment_line_item_scores.late IS 'The work was submitted after the task''s due date; the policy''s late penalty was applied.';

-- An attendance mark can say the learner arrived late, and how many minutes they attended.
ALTER TABLE class_enrollments
    ADD COLUMN late             BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN minutes_attended INTEGER,
    ADD CONSTRAINT chk_class_enrollments_minutes CHECK (minutes_attended IS NULL OR minutes_attended >= 0);

COMMENT ON COLUMN class_enrollments.late IS 'Attended, but arrived late: the course policy''s late credit applies unless minutes are recorded.';
COMMENT ON COLUMN class_enrollments.minutes_attended IS 'Minutes actually attended, when the instructor records them; they replace the late credit.';
