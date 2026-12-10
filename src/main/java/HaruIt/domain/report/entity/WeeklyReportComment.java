package HaruIt.domain.report.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Getter
@Table(
        name = "weekly_report_comment",
        uniqueConstraints = @UniqueConstraint(name = "uk_weekly_report_comment_user_week",
                columnNames = {"user_id", "week_start"})
)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WeeklyReportComment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private LocalDate weekStart;

    @Column(nullable = false, length = 64)
    private String inputHash;

    @Column(nullable = false, length = 1000)
    private String comment;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(nullable = false)
    private Instant generatedAt;
}
