package HaruIt.domain.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "auth_email_rate_limits")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthEmailRateLimit {

    @Id
    @Column(length = 254)
    private String email;

    public AuthEmailRateLimit(String email) {
        this.email = email;
    }
}
