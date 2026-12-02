package HaruIt.domain.report.service;

import HaruIt.domain.records.entity.CaffeineIntake;
import HaruIt.domain.records.entity.CaffeineItem;
import HaruIt.domain.records.entity.Condition;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.CaffeineIntakeRepository;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.records.service.RecordAggregator;
import HaruIt.domain.report.dto.Day;
import HaruIt.domain.report.dto.Summary;
import HaruIt.domain.report.dto.WeeklyReportResponse;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);   // 수요일
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30); // 이번 주 월요일

    private SleepRepository sleepRepository;
    private StudyRepository studyRepository;
    private ConditionRepository conditionRepository;
    private CaffeineIntakeRepository caffeineIntakeRepository;
    private ReportService service;

    @BeforeEach
    void setUp() {
        sleepRepository = mock(SleepRepository.class);
        studyRepository = mock(StudyRepository.class);
        conditionRepository = mock(ConditionRepository.class);
        caffeineIntakeRepository = mock(CaffeineIntakeRepository.class);
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
        RecordAggregator recordAggregator = new RecordAggregator(sleepRepository, studyRepository,
                conditionRepository, caffeineIntakeRepository);
        service = new ReportService(clock, recordAggregator);
    }

    @Test
    void weekStart가_없으면_이번_주_월요일부터_7일을_반환한다() {
        WeeklyReportResponse res = service.getWeekly(1L, null);

        assertThat(res.weekStart()).isEqualTo(MONDAY);
        assertThat(res.weekEnd()).isEqualTo(MONDAY.plusDays(6));
        assertThat(res.days()).hasSize(7);
        assertThat(res.days().getFirst().date()).isEqualTo(MONDAY);
    }

    @Test
    void weekStart가_월요일이_아니면_예외가_발생한다() {
        assertThatThrownBy(() -> service.getWeekly(1L, MONDAY.plusDays(1)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT));
    }

    @Test
    void 날짜별_기록과_주간_요약을_집계한다() {
        LocalDate mon = MONDAY;
        LocalDate tue = MONDAY.plusDays(1);
        CaffeineItem americano = CaffeineItem.preset("아메리카노", 150);
        when(sleepRepository.findAllByUserIdAndSleepDateBetweenOrderByBedTimeAsc(eq(1L), any(), any()))
                .thenReturn(List.of(
                        new Sleep(1L, mon.minusDays(1).atTime(23, 0), mon.atTime(7, 0)),    // 480분
                        new Sleep(1L, tue.minusDays(1).atTime(23, 0), tue.atTime(5, 0))));  // 360분
        when(studyRepository.findAllByUserIdAndStudyDateBetweenOrderByStudyDateAscIdAsc(eq(1L), any(), any()))
                .thenReturn(List.of(
                        new Study(1L, mon, "수학", 30),
                        new Study(1L, mon, "영어", 20),
                        new Study(1L, tue, "국어", 60)));
        when(conditionRepository.findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(eq(1L), any(), any()))
                .thenReturn(List.of(new Condition(1L, mon, 4, null), new Condition(1L, tue, 3, null)));
        when(caffeineIntakeRepository.findAllByUserIdAndIntakeAtGreaterThanEqualAndIntakeAtLessThanOrderByIntakeAtAsc(eq(1L), any(), any()))
                .thenReturn(List.of(
                        new CaffeineIntake(1L, americano, mon.atTime(9, 0)),
                        new CaffeineIntake(1L, americano, mon.atTime(23, 59))));

        WeeklyReportResponse res = service.getWeekly(1L, MONDAY);

        assertThat(res.days().get(0)).isEqualTo(new Day(mon, 480, 50, 4, 300));
        assertThat(res.days().get(1)).isEqualTo(new Day(tue, 360, 60, 3, 0));
        assertThat(res.summary()).isEqualTo(new Summary(420.0, 110, 3.5, 300));
    }

    @Test
    void 기록이_없는_날은_수면_컨디션은_null_학습_카페인은_0이다() {
        WeeklyReportResponse res = service.getWeekly(1L, MONDAY);

        assertThat(res.days()).allSatisfy(d -> {
            assertThat(d.sleepMinutes()).isNull();
            assertThat(d.condition()).isNull();
            assertThat(d.studyMinutes()).isZero();
            assertThat(d.caffeineMg()).isZero();
        });
        assertThat(res.summary()).isEqualTo(new Summary(null, 0, null, 0));
    }

    @Test
    void 평균은_소수점_첫째_자리까지_반올림한다() {
        when(conditionRepository.findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(eq(1L), any(), any()))
                .thenReturn(List.of(
                        new Condition(1L, MONDAY, 4, null),
                        new Condition(1L, MONDAY.plusDays(1), 4, null),
                        new Condition(1L, MONDAY.plusDays(2), 5, null)));   // 13 / 3 = 4.333...

        Summary summary = service.getWeekly(1L, MONDAY).summary();

        assertThat(summary.avgCondition()).isEqualTo(4.3);
    }

    @Test
    void 평균의_소수_둘째_자리가_5면_올림한다() {
        when(conditionRepository.findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(eq(1L), any(), any()))
                .thenReturn(List.of(
                        new Condition(1L, MONDAY, 4, null),
                        new Condition(1L, MONDAY.plusDays(1), 4, null),
                        new Condition(1L, MONDAY.plusDays(2), 4, null),
                        new Condition(1L, MONDAY.plusDays(3), 5, null)));   // 17 / 4 = 4.25

        assertThat(service.getWeekly(1L, MONDAY).summary().avgCondition()).isEqualTo(4.3);
    }
}
