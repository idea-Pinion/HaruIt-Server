CREATE TABLE IF NOT EXISTS auth_verification_challenges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    purpose VARCHAR(32) NOT NULL,
    code_hash CHAR(64) NULL,
    expires_at DATETIME(6) NULL,
    attempts INT NOT NULL DEFAULT 0,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    reset_token_hash CHAR(64) NULL,
    reset_token_expires_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_auth_challenge_email_purpose UNIQUE (email, purpose),
    CONSTRAINT uk_auth_challenge_reset_token UNIQUE (reset_token_hash)
);

CREATE TABLE IF NOT EXISTS auth_email_send_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(254) NOT NULL,
    sent_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_auth_email_send_email_time (email, sent_at)
);

CREATE TABLE IF NOT EXISTS auth_email_rate_limits (
    email VARCHAR(254) NOT NULL,
    PRIMARY KEY (email)
);
