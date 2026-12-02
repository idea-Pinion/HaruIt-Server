INSERT INTO caffeine_item (user_id, name, caffeine_mg, created_at, updated_at)
SELECT NULL, v.name, v.mg, NOW(6), NOW(6)
FROM (SELECT '아메리카노 (355ml)' AS name, 150 AS mg
      UNION ALL SELECT '카페라떼 (355ml)', 75
      UNION ALL SELECT '믹스커피 (1봉)', 60
      UNION ALL SELECT '핫식스 (250ml)', 60
      UNION ALL SELECT '몬스터에너지 (355ml)', 100
      UNION ALL SELECT '레드불 (250ml)', 63
      UNION ALL SELECT '콜라 (355ml)', 34
      UNION ALL SELECT '녹차 (티백 1개)', 20) v
WHERE NOT EXISTS (SELECT 1 FROM caffeine_item WHERE user_id IS NULL);
