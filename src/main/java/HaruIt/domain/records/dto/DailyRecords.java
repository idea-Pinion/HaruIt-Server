package HaruIt.domain.records.dto;

import java.time.LocalDate;
import java.util.Map;

public record DailyRecords(
        Map<LocalDate, Integer> sleepMinutes,
        Map<LocalDate, Integer> studyMinutes,
        Map<LocalDate, Integer> conditionScores,
        Map<LocalDate, Integer> caffeineMg
) {
    public DailyRecords {
        sleepMinutes = Map.copyOf(sleepMinutes);
        studyMinutes = Map.copyOf(studyMinutes);
        conditionScores = Map.copyOf(conditionScores);
        caffeineMg = Map.copyOf(caffeineMg);
    }

    public Integer sleepOn(LocalDate date) {
        return sleepMinutes.get(date);
    }

    public int studyOn(LocalDate date) {
        return studyMinutes.getOrDefault(date, 0);
    }

    public Integer conditionOn(LocalDate date) {
        return conditionScores.get(date);
    }

    public int caffeineOn(LocalDate date) {
        return caffeineMg.getOrDefault(date, 0);
    }
}
