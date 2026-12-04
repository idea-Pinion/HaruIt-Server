package HaruIt.domain.records.repository;

import HaruIt.domain.records.entity.Condition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ConditionRepository extends JpaRepository<Condition, Long> {
    Optional<Condition> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndRecordDate(Long userId, LocalDate recordDate);
    List<Condition> findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(Long userId, LocalDate from, LocalDate to);
    Optional<Condition> findByUserIdAndRecordDate(Long userId, LocalDate recordDate);

    @Modifying(flushAutomatically = true)
    @Query("delete from Condition c where c.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            insert into condition_record (user_id, record_date, score, memo, created_at, updated_at)
            values (:userId, :recordDate, :score, :memo, :now, :now) as new
            on duplicate key update
                score = new.score,
                memo = case when :keepMemo then condition_record.memo else new.memo end,
                updated_at = new.updated_at
            """, nativeQuery = true)
    void upsert(@Param("userId") Long userId,
                @Param("recordDate") LocalDate recordDate,
                @Param("score") int score,
                @Param("memo") String memo,
                @Param("keepMemo") boolean keepMemo,
                @Param("now") LocalDateTime now);
}
