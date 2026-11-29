-- Organisation review gains a third outcome next to approve and reject: request changes, where the admin flags
-- documents for the organisation to replace and resubmit.
--
-- user_domain_mapping.status can now be CHANGES_REQUESTED. The CHECK is dropped rather than widened: allowed
-- values live in DomainApprovalStatus, so they can change without a migration.
ALTER TABLE user_domain_mapping
    DROP CONSTRAINT IF EXISTS chk_user_domain_mapping_status;

-- organisation_documents.status can now be CHANGES_REQUESTED (flagged for re-upload) or SUPERSEDED (replaced by
-- a re-upload, kept for history). A replacement points back at the document it replaces.
ALTER TABLE organisation_documents
    ADD COLUMN IF NOT EXISTS replaces_document_uuid UUID REFERENCES organisation_documents (uuid) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_organisation_documents_replaces
    ON organisation_documents (replaces_document_uuid)
    WHERE replaces_document_uuid IS NOT NULL;
