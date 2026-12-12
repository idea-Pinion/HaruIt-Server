package HaruIt.domain.home.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Getter
@Table(name = "daily_cheer_message")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DailyCheerMessage {
    @Id
    private LocalDate messageDate;

    @Column(nullable = false, length = 200)
    private String message;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(nullable = false)
    private Instant generatedAt;
}
