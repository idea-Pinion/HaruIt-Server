package HaruIt.domain.report.dto;

import java.time.LocalDate;
import java.util.List;

public record RangeReportResponse(
        LocalDate from,
        LocalDate to,
        Summary summary,
        List<Day> days,
        List<SleepPattern> sleeps
) {
}
