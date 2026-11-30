package HaruIt.domain.timer.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Entity
@Getter
@Table(
        name = "timer",
        uniqueConstraints = @UniqueConstraint(name = "uk_timer_user",
        columnNames = "user_id")
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Timer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, length = 30)
    private String subject;

    @Column(nullable = false, updatable = false)
    private Instant startedAt;

    public Timer(Long userId, String subject, Instant startedAt) {
        this.userId = userId;
        this.subject = subject;
        this.startedAt = startedAt;
    }

    public Duration elapsed(Instant now) {
        return Duration.between(startedAt, now);
    }
}
