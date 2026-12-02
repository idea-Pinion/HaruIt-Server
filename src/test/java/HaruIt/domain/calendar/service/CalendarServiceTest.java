package HaruIt.domain.calendar.service;

import HaruIt.domain.calendar.dto.MonthlyCalendarResponse;
import HaruIt.domain.calendar.dto.MonthlyCalendarResponse.Day;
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
import HaruIt.domain.targets.entity.Target;
import HaruIt.domain.targets.entity.TargetCheck;
import HaruIt.domain.targets.repository.TargetCheckRepository;
import HaruIt.domain.targets.repository.TargetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

class CalendarServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    private SleepRepository sleepRepository;
    private StudyRepository studyRepository;
    private ConditionRepository conditionRepository;
    private CaffeineIntakeRepository caffeineIntakeRepository;
    private TargetRepository targetRepository;
    private TargetCheckRepository targetCheckRepository;
    private CalendarService service;

    @BeforeEach
    void setUp() {
        sleepRepository = mock(SleepRepository.class);
        studyRepository = mock(StudyRepository.class);
        targetRepository = mock(TargetRepository.class);
        targetCheckRepository = mock(TargetCheckRepository.class);
        conditionRepository = mock(ConditionRepository.class);
        caffeineIntakeRepository = mock(CaffeineIntakeRepository.class);
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
        RecordAggregator recordAggregator = new RecordAggregator(sleepRepository, studyRepository,
                conditionRepository, caffeineIntakeRepository);
        service = new CalendarService(clock, recordAggregator, targetRepository, targetCheckRepository);
    }

    @Test
    void month가_없으면_이번_달_전체_날짜를_반환한다() {
        MonthlyCalendarResponse res = service.getMonthly(1L, null);

        assertThat(res.month()).isEqualTo(YearMonth.of(2026, 11));
        assertThat(res.days()).hasSize(30);
        assertThat(res.days().getFirst().sleepMinutes()).isNull();
    }

    @Test
    void 날짜별로_기록과_목표_달성을_합산한다() {
        LocalDate d10 = LocalDate.of(2026, 11, 10);
        when(sleepRepository.findAllByUserIdAndSleepDateBetweenOrderByBedTimeAsc(eq(1L), any(), any()))
                .thenReturn(List.of(new Sleep(1L, d10.minusDays(1).atTime(23, 0), d10.atTime(7, 0))));
        when(studyRepository.findAllByUserIdAndStudyDateBetweenOrderByStudyDateAscIdAsc(eq(1L), any(), any()))
                .thenReturn(List.of(new Study(1L, d10, "수학", 30), new Study(1L, d10, "영어", 20)));
        when(targetRepository.findAllActiveBetween(eq(1L), any(), any()))
                .thenReturn(List.of(target(1L, LocalDate.of(2026, 11, 1)), target(2L, LocalDate.of(2026, 11, 15))));
        when(targetCheckRepository.findAllByTargetIdInAndCheckDateBetween(anyList(), any(), any()))
                .thenReturn(List.of(new TargetCheck(1L, d10)));

        List<Day> days = service.getMonthly(1L, YearMonth.of(2026, 11)).days();

        assertThat(days.get(9)).isEqualTo(new Day(d10, 480, 50, null, 0, 1, 1));
        assertThat(days.get(14).totalTargets()).isEqualTo(2);
    }

    @Test
    void 미래_날짜는_목표_수치를_null로_반환한다() {
        when(targetRepository.findAllActiveBetween(eq(1L), any(), any()))
                .thenReturn(List.of(target(1L, LocalDate.of(2026, 11, 1))));

        List<Day> days = service.getMonthly(1L, YearMonth.of(2026, 12)).days();

        assertThat(days).allSatisfy(d -> {
            assertThat(d.checkedTargets()).isNull();
            assertThat(d.totalTargets()).isNull();
        });
    }

    @Test
    void 컨디션과_카페인을_날짜별로_집계한다() {
        LocalDate d10 = LocalDate.of(2026, 11, 10);
        CaffeineItem americano = CaffeineItem.preset("아메리카노", 150);
        when(conditionRepository.findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(eq(1L), any(), any()))
                .thenReturn(List.of(new Condition(1L, d10, 4, null)));
        when(caffeineIntakeRepository.findAllByUserIdAndIntakeAtGreaterThanEqualAndIntakeAtLessThanOrderByIntakeAtAsc(eq(1L), any(), any()))
                .thenReturn(List.of(
                        new CaffeineIntake(1L, americano, d10.atTime(9, 0)),
                        new CaffeineIntake(1L, americano, d10.atTime(23, 59))));

        Day day = service.getMonthly(1L, YearMonth.of(2026, 11)).days().get(9);

        assertThat(day.condition()).isEqualTo(4);
        assertThat(day.caffeineMg()).isEqualTo(300);
    }

    @Test
    void 카페인은_말일_자정_전까지만_조회한다() {
        service.getMonthly(1L, YearMonth.of(2026, 11));

        verify(caffeineIntakeRepository).findAllByUserIdAndIntakeAtGreaterThanEqualAndIntakeAtLessThanOrderByIntakeAtAsc(
                1L, LocalDateTime.of(2026, 11, 1, 0, 0), LocalDateTime.of(2026, 12, 1, 0, 0));
    }

    private static Target target(Long id, LocalDate startDate) {
        Target t = new Target(1L, "목표", startDate);
        ReflectionTestUtils.setField(t, "id", id);
        return t;
    }

    @Test
    void 삭제된_목표도_삭제_전_날짜에는_집계된다() {
        LocalDate d5 = LocalDate.of(2026, 11, 5);
        Target ended = target(1L, LocalDate.of(2026, 11, 1));
        ended.end(LocalDate.of(2026, 11, 20)); // 11/20 삭제
        when(targetRepository.findAllActiveBetween(eq(1L), any(), any()))
                .thenReturn(List.of(ended));
        when(targetCheckRepository.findAllByTargetIdInAndCheckDateBetween(anyList(), any(), any()))
                .thenReturn(List.of(new TargetCheck(1L, d5)));

        List<Day> days = service.getMonthly(1L, YearMonth.of(2026, 11)).days();

        assertThat(days.get(4).checkedTargets()).isEqualTo(1);   // 11/5 → 1/1
        assertThat(days.get(4).totalTargets()).isEqualTo(1);
        assertThat(days.get(19).totalTargets()).isEqualTo(0);    // 11/20(삭제일) → 0
    }
}
