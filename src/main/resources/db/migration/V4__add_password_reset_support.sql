-- Add token version for immediate access-token invalidation.
ALTER TABLE users
ADD COLUMN token_version BIGINT NOT NULL DEFAULT 0;

-- Store password reset tokens securely.
CREATE TABLE password_reset_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash CHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    consumed_at DATETIME(6) DEFAULT NULL,
    revoked_at DATETIME(6) DEFAULT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    PRIMARY KEY (id),

    CONSTRAINT uk_password_reset_token_hash
        UNIQUE (token_hash),

    KEY idx_password_reset_user (user_id),
    KEY idx_password_reset_expiry (expires_at),
    KEY idx_password_reset_user_created (user_id, created_at),

    CONSTRAINT fk_password_reset_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE RESTRICT
) ENGINE=InnoDB;