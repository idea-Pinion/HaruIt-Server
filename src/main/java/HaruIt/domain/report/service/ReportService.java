package HaruIt.domain.report.service;

import HaruIt.domain.records.dto.DailyRecords;
import HaruIt.domain.records.service.RecordAggregator;
import HaruIt.domain.report.dto.Day;
import HaruIt.domain.report.dto.Summary;
import HaruIt.domain.report.dto.WeeklyReportResponse;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {
    private final Clock clock;
    private final RecordAggregator recordAggregator;

    public WeeklyReportResponse getWeekly(Long userId, LocalDate weekStart) {
        if (weekStart == null)
            weekStart = LocalDate.now(clock).with(DayOfWeek.MONDAY);
        if (weekStart.getDayOfWeek() != DayOfWeek.MONDAY)
            throw new CustomException(ErrorCode.INVALID_INPUT, "weekStart는 월요일이어야 합니다.");
        LocalDate weekEnd = weekStart.plusDays(6);

        DailyRecords records = recordAggregator.aggregate(userId, weekStart, weekEnd);

        List<Day> days = weekStart.datesUntil(weekEnd.plusDays(1))
                .map(d -> new Day(
                        d,
                        records.sleepOn(d),
                        records.studyOn(d),
                        records.conditionOn(d),
                        records.caffeineOn(d)))
                .toList();

        Summary summary = new Summary(
                avg(records.sleepMinutes().values()),
                sum(records.studyMinutes().values()),
                avg(records.conditionScores().values()),
                sum(records.caffeineMg().values()));

        return new WeeklyReportResponse(weekStart, weekEnd, summary, days);
    }

    private static Double avg(Collection<Integer> values) {
        if (values.isEmpty()) return null;
        double avg = values.stream().mapToDouble(Integer::doubleValue).average().orElse(0);
        return Math.round(avg * 10) / 10.0;
    }

    private static int sum(Collection<Integer> values) {
        return values.stream().mapToInt(Integer::intValue).sum();
    }
}
