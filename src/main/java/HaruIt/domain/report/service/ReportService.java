package HaruIt.domain.report.service;

import HaruIt.domain.records.dto.DailyRecords;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.records.service.RecordAggregator;
import HaruIt.domain.report.dto.Day;
import HaruIt.domain.report.dto.LifetimeSummaryResponse;
import HaruIt.domain.report.dto.RangeReportResponse;
import HaruIt.domain.report.dto.SleepPattern;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportService {
    // 차트·기간 검색용. 1년(윤년 포함)을 넘기면 응답이 커지고 차트로도 읽기 어렵다.
    static final int MAX_RANGE_DAYS = 366;
    // 누적 통계의 조회 시작일. 서비스 시작 전이라 이보다 이른 기록은 없다.
    static final LocalDate LIFETIME_FROM = LocalDate.of(2000, 1, 1);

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

        List<Sleep> sleeps = recordAggregator.findSleeps(userId, from, to);
        DailyRecords records = recordAggregator.aggregate(userId, from, to, sleeps);
        return new RangeReportResponse(from, to, summarize(records), days(records, from, to),
                sleeps.stream().map(SleepPattern::from).toList());
    }

    public LifetimeSummaryResponse getLifetime(Long userId) {
        DailyRecords records = recordAggregator.aggregate(userId, LIFETIME_FROM, LocalDate.now(clock));

        Set<LocalDate> recordedDates = new HashSet<>();
        recordedDates.addAll(records.sleepMinutes().keySet());
        recordedDates.addAll(records.studyMinutes().keySet());
        recordedDates.addAll(records.conditionScores().keySet());
        recordedDates.addAll(records.caffeineMg().keySet());

        return new LifetimeSummaryResponse(
                recordedDates.stream().min(LocalDate::compareTo).orElse(null),
                recordedDates.size(),
                avg(records.sleepMinutes().values()),
                avg(records.conditionScores().values()),
                sum(records.studyMinutes().values()),
                sum(records.caffeineMg().values()));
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
