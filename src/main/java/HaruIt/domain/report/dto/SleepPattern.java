package HaruIt.domain.report.dto;

import HaruIt.domain.records.entity.Sleep;

import java.time.LocalDate;
import java.time.LocalDateTime;

// 수면 패턴 차트용: 하루 합계(Day.sleepMinutes)로는 취침·기상 시각을 그릴 수 없어 기록 단위로 내려준다
public record SleepPattern(
        LocalDate sleepDate,
        LocalDateTime bedTime,
        LocalDateTime wakeTime,
        long sleepMinutes
) {
    public static SleepPattern from(Sleep s) {
        return new SleepPattern(s.getSleepDate(), s.getBedTime(), s.getWakeTime(), s.getSleepMinutes());
    }
}
