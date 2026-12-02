package HaruIt.domain.targets.entity;

import HaruIt.global.entity.BaseTimeEntity;
import HaruIt.global.exception.CustomException;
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
import HaruIt.global.exception.ErrorCode;

import java.time.LocalDate;

@Entity
@Getter
@Table(name = "target", indexes = @Index(name = "idx_target_user_id", columnList = "user_id"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Target extends BaseTimeEntity {
    private static final int MAX_TITLE_LENGTH = 50;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, length = MAX_TITLE_LENGTH)
    private String title;

    @Column(nullable = false, updatable = false)
    private LocalDate startDate;

    @Column
    private LocalDate endDate;

    public void end(LocalDate today) {
        this.endDate = today;
    }

    public boolean isActiveOn(LocalDate date) {
        return !date.isBefore(startDate) && (endDate == null || date.isBefore(endDate));
    }

    public Target(Long userId, String title, LocalDate startDate) {
        validateTitle(title);
        this.userId = userId;
        this.title = title;
        this.startDate = startDate;
    }

    public void rename(String title) {
        validateTitle(title);
        this.title = title;
    }

    public void validateCheckable(LocalDate date, LocalDate today) {
        if (date.isBefore(startDate) || date.isAfter(today))
            throw new CustomException(ErrorCode.INVALID_CHECK_DATE);
    }

    public void validateTitle(String title) {
        if (title == null || title.isBlank() || title.length() > MAX_TITLE_LENGTH)
            throw new CustomException(ErrorCode.INVALID_TARGET_TITLE);
    }
}
