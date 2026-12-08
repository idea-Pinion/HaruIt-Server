package HaruIt.domain.auth.repository;

import HaruIt.domain.auth.entity.AuthEmailSendLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface AuthEmailSendLogRepository extends JpaRepository<AuthEmailSendLog, Long> {
    long countByEmailAndSentAtAfter(String email, Instant sentAt);
    boolean existsByEmailAndSentAtAfter(String email, Instant sentAt);
    @Modifying
    @Query("delete from AuthEmailSendLog l where l.email = :email and l.sentAt < :before")
    int deleteOldLogs(@Param("email") String email, @Param("before") Instant before);

    @Modifying(flushAutomatically = true)
    @Query("delete from AuthEmailSendLog l where l.email = :email")
    void deleteAllByEmail(@Param("email") String email);

    @Modifying
    @Query("delete from AuthEmailSendLog l where l.sentAt < :before")
    int deleteAllSentBefore(@Param("before") Instant before);
}
