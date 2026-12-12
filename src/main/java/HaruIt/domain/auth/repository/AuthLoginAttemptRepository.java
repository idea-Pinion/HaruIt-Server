package HaruIt.domain.auth.repository;

import HaruIt.domain.auth.entity.AuthLoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface AuthLoginAttemptRepository extends JpaRepository<AuthLoginAttempt, String> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            insert into auth_login_attempts (email, failed_count, window_started_at, locked_until)
            values (:email, 1, :now, null)
            on duplicate key update
                failed_count = if(window_started_at < :windowStart or locked_until <= :now, 1, failed_count + 1),
                window_started_at = if(window_started_at < :windowStart or locked_until <= :now, :now, window_started_at),
                locked_until = if(failed_count >= :maxFailures, :lockUntil, if(locked_until <= :now, null, locked_until))
            """, nativeQuery = true)
    void recordFailure(@Param("email") String email,
                       @Param("now") Instant now,
                       @Param("windowStart") Instant windowStart,
                       @Param("maxFailures") int maxFailures,
                       @Param("lockUntil") Instant lockUntil);

    @Modifying(flushAutomatically = true)
    @Query("delete from AuthLoginAttempt a where a.email = :email")
    void deleteByEmail(@Param("email") String email);

    @Modifying
    @Query("""
            delete from AuthLoginAttempt a
            where a.windowStartedAt < :windowStart
              and (a.lockedUntil is null or a.lockedUntil < :now)
            """)
    int deleteAllExpired(@Param("windowStart") Instant windowStart, @Param("now") Instant now);
}
