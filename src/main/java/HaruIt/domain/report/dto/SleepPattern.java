package HaruIt.domain.report.dto;

import HaruIt.domain.records.entity.Sleep;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record SleepPattern(
        LocalDate sleepDate,
        LocalDateTime bedTime,
        LocalDateTime wakeTime,
        int sleepMinutes
) {
    public static SleepPattern from(Sleep sleep) {
        return new SleepPattern(sleep.getSleepDate(), sleep.getBedTime(), sleep.getWakeTime(),
                (int) sleep.getSleepMinutes());
    }
}
