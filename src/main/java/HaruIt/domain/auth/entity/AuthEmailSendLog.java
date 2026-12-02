package HaruIt.domain.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "auth_email_send_logs", indexes = {
        @Index(name = "idx_auth_email_send_email_time", columnList = "email, sent_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthEmailSendLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    public AuthEmailSendLog(String email, Instant sentAt) {
        this.email = email;
        this.sentAt = sentAt;
    }
}
