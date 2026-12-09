-- 알림 기능 제거 1단계: 코드는 더 이상 이 컬럼들과 device 테이블을 쓰지 않음
-- 롤백할 수 있도록 테이블·컬럼은 남겨 두고, 2단계(V9)에서 삭제 예정

-- 기존 기기 토큰 정리 (탈퇴 시 device → users FK 위반 방지)
DELETE FROM device;

-- 코드에서 필드를 지워도 INSERT가 실패하지 않도록 NOT NULL 컬럼에 기본값 설정
ALTER TABLE users
    ALTER COLUMN bedtime_alarm SET DEFAULT b'1',
ALTER COLUMN bedtime_alarm_minutes_before SET DEFAULT 30,
    ALTER COLUMN caffeine_alarm SET DEFAULT b'1',
    ALTER COLUMN weekly_report_alarm SET DEFAULT b'1';
