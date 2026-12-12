ALTER TABLE society_memberships
    ADD COLUMN rejection_reason VARCHAR(1000);

-- A reason only makes sense on a rejected membership.
ALTER TABLE society_memberships
    ADD CONSTRAINT chk_membership_rejection_reason
        CHECK (rejection_reason IS NULL OR status = 'REJECTED');