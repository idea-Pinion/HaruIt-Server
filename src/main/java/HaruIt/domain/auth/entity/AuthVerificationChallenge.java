package HaruIt.domain.auth.entity;

import HaruIt.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(
        name = "auth_verification_challenges",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_auth_challenge_email_purpose", columnNames = {"email", "purpose"}),
                @UniqueConstraint(name = "uk_auth_challenge_reset_token", columnNames = "reset_token_hash")
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthVerificationChallenge extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 32)
    private String purpose;

    @Column(name = "code_hash", length = 64)
    private String codeHash;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private boolean verified;

    @Column(name = "reset_token_hash", length = 64)
    private String resetTokenHash;

    @Column(name = "reset_token_expires_at")
    private Instant resetTokenExpiresAt;

    public AuthVerificationChallenge(String email, String purpose) {
        this.email = email;
        this.purpose = purpose;
    }

    public void issueCode(String codeHash, Instant expiresAt) {
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.attempts = 0;
        this.verified = false;
        this.resetTokenHash = null;
        this.resetTokenExpiresAt = null;
    }

    public boolean hasIssuedCode() {
        return codeHash != null;
    }

    public boolean isCodeExpired(Instant now) {
        return codeHash == null || expiresAt == null || now.isAfter(expiresAt);
    }

    public int recordFailedAttempt() {
        return ++attempts;
    }

    public void markEmailVerified(Instant verifiedUntil) {
        this.codeHash = null;
        this.expiresAt = verifiedUntil;
        this.attempts = 0;
        this.verified = true;
    }

    public boolean isEmailVerified(Instant now) {
        return verified && expiresAt != null && !now.isAfter(expiresAt);
    }

    public void issueResetToken(String tokenHash, Instant tokenExpiresAt) {
        this.codeHash = null;
        this.attempts = 0;
        this.verified = false;
        this.resetTokenHash = tokenHash;
        this.resetTokenExpiresAt = tokenExpiresAt;
    }

    public boolean isResetTokenExpired(Instant now) {
        return resetTokenHash == null
                || resetTokenExpiresAt == null
                || now.isAfter(resetTokenExpiresAt);
    }

    public void consumeResetToken() {
        this.resetTokenHash = null;
        this.resetTokenExpiresAt = null;
    }

    public void invalidateCode() {
        this.codeHash = null;
        this.expiresAt = null;
        this.attempts = 0;
        this.verified = false;
    }
}
