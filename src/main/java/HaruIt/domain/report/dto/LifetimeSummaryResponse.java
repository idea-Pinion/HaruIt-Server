package HaruIt.domain.report.dto;

import java.time.LocalDate;

public record LifetimeSummaryResponse(
        LocalDate firstRecordDate,
        int recordDays,
        Double avgSleepMinutes,
        Double avgCondition,
        int totalStudyMinutes,
        int totalCaffeineMg
) {
}
