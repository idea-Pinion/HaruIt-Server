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
import HaruIt.domain.report.dto.LifetimeSummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LifetimeSummaryTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    private static final LocalDate D1 = LocalDate.of(2026, 9, 1);
    private static final LocalDate D2 = LocalDate.of(2026, 10, 15);
    private static final LocalDate D3 = LocalDate.of(2026, 12, 1);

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
        service = new ReportService(clock, new RecordAggregator(sleepRepository, studyRepository,
                conditionRepository, caffeineIntakeRepository));
    }

    @Test
    void 기록이_없으면_0과_null을_반환한다() {
        assertThat(service.getLifetime(1L))
                .isEqualTo(new LifetimeSummaryResponse(null, 0, null, null, 0, 0));
    }

    @Test
    void 종류와_관계없이_기록한_날을_한_번씩_센다() {
        when(sleepRepository.findAllByUserIdAndSleepDateBetweenOrderByBedTimeAsc(eq(1L), any(), any()))
                .thenReturn(List.of(
                        new Sleep(1L, D2.minusDays(1).atTime(23, 0), D2.atTime(7, 0)),     // 480분
                        new Sleep(1L, D3.minusDays(1).atTime(23, 0), D3.atTime(6, 0))));   // 420분
        when(studyRepository.findAllByUserIdAndStudyDateBetweenOrderByStudyDateAscIdAsc(eq(1L), any(), any()))
                .thenReturn(List.of(new Study(1L, D1, "수학", 30), new Study(1L, D2, "영어", 90)));
        when(conditionRepository.findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(eq(1L), any(), any()))
                .thenReturn(List.of(new Condition(1L, D2, 4, null), new Condition(1L, D3, 5, null)));
        when(caffeineIntakeRepository.findAllByUserIdAndIntakeAtGreaterThanEqualAndIntakeAtLessThanOrderByIntakeAtAsc(eq(1L), any(), any()))
                .thenReturn(List.of(new CaffeineIntake(1L, CaffeineItem.preset("아메리카노", 150), D3.atTime(9, 0))));

        LifetimeSummaryResponse res = service.getLifetime(1L);

        // D1(학습), D2(수면·학습·컨디션), D3(수면·컨디션·카페인) → 3일
        assertThat(res).isEqualTo(new LifetimeSummaryResponse(D1, 3, 450.0, 4.5, 120, 150));
    }

    @Test
    void 오늘까지의_기록을_조회한다() {
        service.getLifetime(1L);

        verify(studyRepository).findAllByUserIdAndStudyDateBetweenOrderByStudyDateAscIdAsc(
                1L, ReportService.LIFETIME_FROM, TODAY);
    }
}
