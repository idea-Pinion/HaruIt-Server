-- =========================================================
-- V2: 기본 제공 카페인 음료 (기존 CaffeineItemInitializer 대체)
--  - user_id NULL = preset
--  - Flyway가 1회만 실행하므로 다중 인스턴스 동시 기동 시 중복 insert 없음
-- =========================================================
INSERT INTO caffeine_item (user_id, name, caffeine_mg, created_at, updated_at)
VALUES (NULL, '아메리카노 (355ml)', 150, NOW(6), NOW(6)),
       (NULL, '카페라떼 (355ml)', 75, NOW(6), NOW(6)),
       (NULL, '믹스커피 (1봉)', 60, NOW(6), NOW(6)),
       (NULL, '핫식스 (250ml)', 60, NOW(6), NOW(6)),
       (NULL, '몬스터에너지 (355ml)', 100, NOW(6), NOW(6)),
       (NULL, '레드불 (250ml)', 63, NOW(6), NOW(6)),
       (NULL, '콜라 (355ml)', 34, NOW(6), NOW(6)),
       (NULL, '녹차 (티백 1개)', 20, NOW(6), NOW(6));
