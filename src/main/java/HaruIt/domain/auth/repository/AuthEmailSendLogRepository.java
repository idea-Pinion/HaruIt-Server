package HaruIt.domain.auth.repository;

import HaruIt.domain.auth.entity.AuthEmailSendLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface AuthEmailSendLogRepository extends JpaRepository<AuthEmailSendLog, Long> {
    long countByEmailAndSentAtAfter(String email, Instant sentAt);
    boolean existsByEmailAndSentAtAfter(String email, Instant sentAt);
    long deleteBySentAtBefore(Instant sentAt);
}
