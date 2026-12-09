DROP TABLE device;

ALTER TABLE users
DROP COLUMN bedtime_alarm,
    DROP COLUMN bedtime_alarm_minutes_before,
    DROP COLUMN caffeine_alarm,
    DROP COLUMN weekly_report_alarm;
