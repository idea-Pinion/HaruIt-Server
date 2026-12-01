package HaruIt.domain.calendar.dto;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public record MonthlyCalendarResponse(
        YearMonth month,
        List<Day> days
) {
    public record Day(
            LocalDate date,
            Integer sleepMinutes,
            int studyMinutes,
            Integer condition,
            int caffeineMg,
            Integer checkedTargets,
            Integer totalTargets
    ) {}
}
