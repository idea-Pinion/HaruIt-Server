-- =========================================================
-- V1: 초기 스키마 (현재 JPA 엔티티 기준)
--  - 타입 매핑은 Hibernate MySQL Dialect 기본값을 따름
--    LocalDateTime/Instant -> datetime(6), LocalTime -> time(6), boolean -> bit
--  - unique 제약 이름은 엔티티 @UniqueConstraint 이름과 동일하게 유지 (DbErrors 로그용)
-- =========================================================

-- ---------- users ----------
CREATE TABLE users
(
    id                           BIGINT       NOT NULL AUTO_INCREMENT,
    email                        VARCHAR(255) NOT NULL,
    password                     VARCHAR(255) NOT NULL,
    nickname                     VARCHAR(20)  NOT NULL,
    -- SleepSetting (@Embedded)
    target_bed_time              TIME(6)      NOT NULL,
    target_wake_time             TIME(6)      NOT NULL,
    -- NotificationSetting (@Embedded)
    bedtime_alarm                BIT          NOT NULL,
    bedtime_alarm_minutes_before INT          NOT NULL,
    caffeine_alarm               BIT          NOT NULL,
    weekly_report_alarm          BIT          NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE device
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    token        VARCHAR(512) NOT NULL,
    platform     VARCHAR(10)  NOT NULL,
    last_seen_at DATETIME(6)  NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_device_token UNIQUE (token),
    CONSTRAINT fk_device_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------- records ----------
CREATE TABLE sleep_record
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    bed_time   DATETIME(6) NOT NULL,
    wake_time  DATETIME(6) NOT NULL,
    sleep_date DATE        NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_sleep_user_date (user_id, sleep_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE study
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    study_date DATE        NOT NULL,
    subject    VARCHAR(30) NOT NULL,
    minutes    INT         NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_study_user_date (user_id, study_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE condition_record
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    record_date DATE         NOT NULL,
    score       INT          NOT NULL,
    memo        VARCHAR(200) NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_condition_user_date UNIQUE (user_id, record_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE caffeine_item
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    user_id     BIGINT      NULL, -- NULL이면 기본 제공(preset) 음료
    name        VARCHAR(30) NOT NULL,
    caffeine_mg INT         NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_caffeine_item_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE caffeine_intake
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    user_id     BIGINT      NOT NULL,
    item_id     BIGINT      NOT NULL, -- 음료 삭제 후에도 기록 보존을 위해 FK 없음 (item_name, caffeine_mg 스냅샷)
    item_name   VARCHAR(30) NOT NULL,
    caffeine_mg INT         NOT NULL,
    intake_at   DATETIME(6) NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_caffeine_intake_user_at (user_id, intake_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------- targets ----------
CREATE TABLE target
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    title      VARCHAR(50) NOT NULL,
    start_date DATE        NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_target_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE target_check
(
    id         BIGINT NOT NULL AUTO_INCREMENT,
    target_id  BIGINT NOT NULL,
    check_date DATE   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_target_check_target_date UNIQUE (target_id, check_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------- timer ----------
CREATE TABLE timer
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    subject    VARCHAR(30) NOT NULL,
    started_at DATETIME(6) NOT NULL, -- Instant (hibernate.jdbc.time_zone=UTC 기준 저장)
    PRIMARY KEY (id),
    CONSTRAINT uk_timer_user UNIQUE (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
