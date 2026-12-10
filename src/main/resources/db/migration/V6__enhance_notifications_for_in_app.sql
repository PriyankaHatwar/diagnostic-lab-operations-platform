-- ==========================================
-- V6: Enhance notifications for in-app support
-- ==========================================

-- 1. Allow IN_APP notifications.
ALTER TABLE notifications
    DROP CHECK chk_notifications_channel;

ALTER TABLE notifications
    ADD CONSTRAINT chk_notifications_channel
    CHECK (channel IN ('EMAIL', 'SMS', 'IN_APP'));

-- 2. Allow recipient to be NULL for in-app notifications.
ALTER TABLE notifications
    MODIFY COLUMN recipient VARCHAR(254) NULL;

-- 3. Store the organization membership receiving an in-app notification.
ALTER TABLE notifications
    ADD COLUMN recipient_membership_id BIGINT NULL AFTER recipient;

-- 4. Track when an in-app notification is read.
ALTER TABLE notifications
    ADD COLUMN read_at DATETIME(6) NULL AFTER sent_at;

-- 5. Ensure the recipient belongs to the same organization.
ALTER TABLE notifications
    ADD CONSTRAINT fk_notifications_recipient_membership
    FOREIGN KEY (organization_id, recipient_membership_id)
    REFERENCES organization_memberships (organization_id, id)
    ON DELETE RESTRICT;

-- 6. Validate recipient fields according to notification channel.
ALTER TABLE notifications
    ADD CONSTRAINT chk_notifications_recipient
    CHECK (
        (
            channel = 'EMAIL'
            AND recipient IS NOT NULL
            AND recipient_membership_id IS NULL
        )
        OR
        (
            channel = 'IN_APP'
            AND recipient IS NULL
            AND recipient_membership_id IS NOT NULL
        )
        OR
        (
            channel = 'SMS'
            AND recipient IS NOT NULL
            AND recipient_membership_id IS NULL
        )
    );

-- 7. Support efficient in-app notification retrieval.
CREATE INDEX idx_notifications_in_app_recipient
    ON notifications (
        organization_id,
        recipient_membership_id,
        channel,
        status,
        created_at
    );