CREATE TABLE weekly_report_comment
(
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    user_id      BIGINT        NOT NULL,
    week_start   DATE          NOT NULL,
    input_hash   VARCHAR(64)   NOT NULL, -- SHA-256(프롬프트 버전 + 모델 + 집계 입력)
    comment      VARCHAR(1000) NOT NULL,
    model        VARCHAR(100)  NOT NULL,
    generated_at DATETIME(6)   NOT NULL, -- Instant (hibernate.jdbc.time_zone=UTC 기준 저장)
    PRIMARY KEY (id),
    CONSTRAINT uk_weekly_report_comment_user_week UNIQUE (user_id, week_start)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
