package HaruIt.domain.users.entity;

import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SleepSetting {
    public static final int CAFFEINE_CUTOFF_HOURS = 6;

    @Column(nullable = false)
    private LocalTime targetBedTime = LocalTime.of(23, 0);

    @Column(nullable = false)
    private LocalTime targetWakeTime = LocalTime.of(7,0);

    public void update(LocalTime bedTime, LocalTime wakeTime) {
        LocalTime newBed = bedTime != null ? bedTime : this.targetBedTime;
        LocalTime newWake = wakeTime != null ? wakeTime : this.targetWakeTime;
        if (newBed.equals(newWake)) {
            throw new CustomException(ErrorCode.INVALID_SLEEP_TIME);
        }
        this.targetBedTime = newBed;
        this.targetWakeTime = newWake;
    }

    public LocalDateTime bedTimeOf(LocalDate night) {
        LocalDateTime bedTime = night.atTime(targetBedTime);
        return targetBedTime.isBefore(targetWakeTime) ? bedTime.plusDays(1) : bedTime;
    }

    public LocalDateTime caffeineCutoffOf(LocalDate night) {
        return bedTimeOf(night).minusHours(CAFFEINE_CUTOFF_HOURS);
    }

    public LocalDate nightOf(LocalDateTime time) {
        return time.toLocalTime().isBefore(targetWakeTime) ? time.toLocalDate().minusDays(1) : time.toLocalDate();
    }

    public Duration targetSleepDuration() {
        Duration d = Duration.between(targetBedTime, targetWakeTime);
        return d.isNegative() ? d.plusDays(1) : d;
    }
}
