package HaruIt.domain.calendar.service;

import HaruIt.domain.calendar.dto.MonthlyCalendarResponse;
import HaruIt.domain.calendar.dto.MonthlyCalendarResponse.Day;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.CaffeineIntakeRepository;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.targets.entity.Target;
import HaruIt.domain.targets.entity.TargetCheck;
import HaruIt.domain.targets.repository.TargetCheckRepository;
import HaruIt.domain.targets.repository.TargetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CalendarServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    private SleepRepository sleepRepository;
    private StudyRepository studyRepository;
    private TargetRepository targetRepository;
    private TargetCheckRepository targetCheckRepository;
    private CalendarService service;

    @BeforeEach
    void setUp() {
        sleepRepository = mock(SleepRepository.class);
        studyRepository = mock(StudyRepository.class);
        targetRepository = mock(TargetRepository.class);
        targetCheckRepository = mock(TargetCheckRepository.class);
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
        service = new CalendarService(clock, sleepRepository, studyRepository,
                mock(ConditionRepository.class), mock(CaffeineIntakeRepository.class),
                targetRepository, targetCheckRepository);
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
        when(targetRepository.findAllByUserIdAndStartDateLessThanEqualOrderByIdAsc(eq(1L), any()))
                .thenReturn(List.of(target(1L, LocalDate.of(2026, 11, 1)), target(2L, LocalDate.of(2026, 11, 15))));
        when(targetCheckRepository.findAllByTargetIdInAndCheckDateBetween(anyList(), any(), any()))
                .thenReturn(List.of(new TargetCheck(1L, d10)));

        List<Day> days = service.getMonthly(1L, YearMonth.of(2026, 11)).days();

        assertThat(days.get(9)).isEqualTo(new Day(d10, 480, 50, null, 0, 1, 1));
        assertThat(days.get(14).totalTargets()).isEqualTo(2);
    }

    @Test
    void 미래_날짜는_목표_수치를_null로_반환한다() {
        when(targetRepository.findAllByUserIdAndStartDateLessThanEqualOrderByIdAsc(eq(1L), any()))
                .thenReturn(List.of(target(1L, LocalDate.of(2026, 11, 1))));

        List<Day> days = service.getMonthly(1L, YearMonth.of(2026, 12)).days();

        assertThat(days).allSatisfy(d -> {
            assertThat(d.checkedTargets()).isNull();
            assertThat(d.totalTargets()).isNull();
        });
    }

    private static Target target(Long id, LocalDate startDate) {
        Target t = new Target(1L, "목표", startDate);
        ReflectionTestUtils.setField(t, "id", id);
        return t;
    }
}