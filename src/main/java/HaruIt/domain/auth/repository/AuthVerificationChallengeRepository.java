package HaruIt.domain.auth.repository;

import HaruIt.domain.auth.entity.AuthVerificationChallenge;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface AuthVerificationChallengeRepository
        extends JpaRepository<AuthVerificationChallenge, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from AuthVerificationChallenge c where c.email = :email and c.purpose = :purpose")
    Optional<AuthVerificationChallenge> findForUpdate(
            @Param("email") String email,
            @Param("purpose") String purpose
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from AuthVerificationChallenge c where c.resetTokenHash = :tokenHash")
    Optional<AuthVerificationChallenge> findByResetTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    void deleteByEmailAndPurpose(String email, String purpose);

    @Modifying(flushAutomatically = true)
    @Query("delete from AuthVerificationChallenge c where c.email = :email")
    void deleteAllByEmail(@Param("email") String email);

    @Modifying
    @Query("""
            delete from AuthVerificationChallenge c
            where (c.expiresAt is null or c.expiresAt < :before)
              and (c.resetTokenExpiresAt is null or c.resetTokenExpiresAt < :before)
            """)
    int deleteAllExpiredBefore(@Param("before") Instant before);
}
