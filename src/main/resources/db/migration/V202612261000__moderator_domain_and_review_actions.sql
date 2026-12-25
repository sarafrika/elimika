-- Course review and the moderator role (client feedback of 25 December 2026, item 5).
--
-- A moderator is a reviewer a platform admin appoints: they read any course and decide on courses
-- submitted for review (approve and publish, request changes, reject), without the rest of a
-- platform admin's powers.
INSERT INTO user_domain (domain_name)
SELECT 'moderator'
WHERE NOT EXISTS (SELECT 1 FROM user_domain WHERE domain_name = 'moderator');

-- The review trail now records the creator's submission and a moderator's request for changes
-- alongside the approve, reject and revoke decisions.
COMMENT ON COLUMN content_moderation_history.action IS
    'submitted (by the creator, with an optional note), approved, changes_requested, rejected or revoked.';
