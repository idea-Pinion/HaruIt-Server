package HaruIt.domain.auth.repository;

import HaruIt.domain.auth.entity.AuthEmailRateLimit;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AuthEmailRateLimitRepository extends JpaRepository<AuthEmailRateLimit, String> {

    @Modifying
    @Query(value = "INSERT INTO auth_email_rate_limits (email) VALUES (:email) " +
            "ON DUPLICATE KEY UPDATE email = VALUES(email)", nativeQuery = true)
    void createIfAbsent(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from AuthEmailRateLimit r where r.email = :email")
    Optional<AuthEmailRateLimit> findForUpdate(@Param("email") String email);

    @Modifying(flushAutomatically = true)
    @Query("delete from AuthEmailRateLimit r where r.email = :email")
    void deleteAllByEmail(@Param("email") String email);

    @Modifying
    @Query("""
            delete from AuthEmailRateLimit r
            where not exists (select 1 from AuthEmailSendLog l where l.email = r.email)
            """)
    int deleteAllWithoutSendLogs();
}
