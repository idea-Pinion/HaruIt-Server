CREATE TABLE auth_login_attempts
(
    email             VARCHAR(254) NOT NULL,
    failed_count      INT          NOT NULL,
    window_started_at DATETIME(6)  NOT NULL, -- 실패 집계 구간 시작 시각
    locked_until      DATETIME(6)  NULL,     -- 이 시각까지 로그인 차단
    PRIMARY KEY (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
