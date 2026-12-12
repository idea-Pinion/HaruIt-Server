CREATE TABLE daily_cheer_message
(
    message_date DATE         NOT NULL,
    message      VARCHAR(200) NOT NULL,
    model        VARCHAR(100) NOT NULL,
    generated_at DATETIME(6)  NOT NULL, -- Instant (hibernate.jdbc.time_zone=UTC 기준 저장)
    PRIMARY KEY (message_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
