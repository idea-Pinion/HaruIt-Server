package HaruIt.domain.report.service;

import HaruIt.domain.records.dto.DailyRecords;
import HaruIt.domain.records.service.RecordAggregator;
import HaruIt.domain.report.dto.Day;
import HaruIt.domain.report.dto.RangeReportResponse;
import HaruIt.domain.report.dto.Summary;
import HaruIt.domain.report.dto.WeeklyReportResponse;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import HaruIt.global.util.WeekStart;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {
    static final int MAX_RANGE_DAYS = 366;

    private final Clock clock;
    private final RecordAggregator recordAggregator;

    public WeeklyReportResponse getWeekly(Long userId, LocalDate weekStart) {
        if (weekStart == null)
            weekStart = LocalDate.now(clock).with(DayOfWeek.MONDAY);
        WeekStart.requireMonday(weekStart);
        LocalDate weekEnd = weekStart.plusDays(6);

        DailyRecords records = recordAggregator.aggregate(userId, weekStart, weekEnd);
        return new WeeklyReportResponse(weekStart, weekEnd, summarize(records), days(records, weekStart, weekEnd));
    }

    public RangeReportResponse getRange(Long userId, LocalDate from, LocalDate to) {
        if (from.isAfter(to))
            throw new CustomException(ErrorCode.INVALID_INPUT, "from은 to보다 늦을 수 없습니다.");
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_RANGE_DAYS)
            throw new CustomException(ErrorCode.INVALID_INPUT, "조회 기간은 최대 " + MAX_RANGE_DAYS + "일입니다.");

        DailyRecords records = recordAggregator.aggregate(userId, from, to);
        return new RangeReportResponse(from, to, summarize(records), days(records, from, to));
    }

    private static List<Day> days(DailyRecords records, LocalDate from, LocalDate to) {
        return from.datesUntil(to.plusDays(1))
                .map(d -> new Day(
                        d,
                        records.sleepOn(d),
                        records.studyOn(d),
                        records.conditionOn(d),
                        records.caffeineOn(d)))
                .toList();
    }

    private static Summary summarize(DailyRecords records) {
        return new Summary(
                avg(records.sleepMinutes().values()),
                sum(records.studyMinutes().values()),
                avg(records.conditionScores().values()),
                sum(records.caffeineMg().values()));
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
