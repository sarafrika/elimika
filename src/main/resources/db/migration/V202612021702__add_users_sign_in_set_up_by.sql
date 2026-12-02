-- The guardian who set up sign-in for a learner they manage. Non-null marks a Sarafrika ID a guardian created, so
-- while its email is unconfirmed the guardian may replace it; a learner's own account never carries it.
ALTER TABLE users
    ADD COLUMN sign_in_set_up_by UUID REFERENCES users (uuid) ON DELETE SET NULL;

COMMENT ON COLUMN users.sign_in_set_up_by IS
    'Guardian who set up this learner''s sign-in; null for accounts the person created themselves';
