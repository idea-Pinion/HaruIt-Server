package HaruIt.domain.report.repository;

import HaruIt.domain.report.entity.WeeklyReportComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

public interface WeeklyReportCommentRepository extends JpaRepository<WeeklyReportComment, Long> {
    Optional<WeeklyReportComment> findByUserIdAndWeekStart(Long userId, LocalDate weekStart);

    // 같은 주에 동시 요청이 와도 유니크 키 충돌 없이 마지막 결과로 덮어쓴다
    @Transactional
    @Modifying
    @Query(value = """
            INSERT INTO weekly_report_comment (user_id, week_start, input_hash, comment, model, generated_at)
            VALUES (:userId, :weekStart, :inputHash, :comment, :model, :generatedAt) AS new
            ON DUPLICATE KEY UPDATE
                input_hash = new.input_hash,
                comment = new.comment,
                model = new.model,
                generated_at = new.generated_at
            """, nativeQuery = true)
    void upsert(@Param("userId") Long userId,
                @Param("weekStart") LocalDate weekStart,
                @Param("inputHash") String inputHash,
                @Param("comment") String comment,
                @Param("model") String model,
                @Param("generatedAt") Instant generatedAt);

    @Modifying(flushAutomatically = true)
    @Query("delete from WeeklyReportComment c where c.userId = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
