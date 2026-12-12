package HaruIt.domain.home.repository;

import HaruIt.domain.home.entity.DailyCheerMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

public interface DailyCheerMessageRepository extends JpaRepository<DailyCheerMessage, LocalDate> {
    @Transactional
    @Modifying
    @Query(value = """
            INSERT INTO daily_cheer_message (message_date, message, model, generated_at)
            VALUES (:messageDate, :message, :model, :generatedAt)
            ON DUPLICATE KEY UPDATE message_date = message_date
            """, nativeQuery = true)
    void insertIfAbsent(@Param("messageDate") LocalDate messageDate,
                        @Param("message") String message,
                        @Param("model") String model,
                        @Param("generatedAt") Instant generatedAt);
}
