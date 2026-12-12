package HaruIt.domain.report.service;

import HaruIt.domain.records.entity.Condition;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.CaffeineIntakeRepository;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.records.service.RecordAggregator;
import HaruIt.domain.report.dto.Day;
import HaruIt.domain.report.dto.RangeReportResponse;
import HaruIt.domain.report.dto.SleepPattern;
import HaruIt.domain.report.dto.Summary;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReportRangeTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDate FROM = LocalDate.of(2026, 11, 3);
    private static final LocalDate TO = LocalDate.of(2026, 11, 12);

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
        Clock clock = Clock.fixed(LocalDate.of(2026, 12, 2).atStartOfDay(ZONE).toInstant(), ZONE);
        service = new ReportService(clock, new RecordAggregator(sleepRepository, studyRepository,
                conditionRepository, caffeineIntakeRepository));
    }

    @Test
    void 시작일과_종료일을_포함한_모든_날짜를_반환한다() {
        RangeReportResponse res = service.getRange(1L, FROM, TO);

        assertThat(res.from()).isEqualTo(FROM);
        assertThat(res.to()).isEqualTo(TO);
        assertThat(res.days()).hasSize(10);
        assertThat(res.days().getFirst().date()).isEqualTo(FROM);
        assertThat(res.days().getLast().date()).isEqualTo(TO);
    }

    @Test
    void 하루만_조회할_수_있다() {
        assertThat(service.getRange(1L, FROM, FROM).days()).hasSize(1);
    }

    @Test
    void 기간_안의_기록을_날짜별로_집계하고_요약한다() {
        when(studyRepository.findAllByUserIdAndStudyDateBetweenOrderByStudyDateAscIdAsc(eq(1L), eq(FROM), eq(TO)))
                .thenReturn(List.of(new Study(1L, FROM, "수학", 40), new Study(1L, TO, "영어", 20)));
        when(conditionRepository.findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(eq(1L), eq(FROM), eq(TO)))
                .thenReturn(List.of(new Condition(1L, FROM, 5, null), new Condition(1L, TO, 2, null)));

        RangeReportResponse res = service.getRange(1L, FROM, TO);

        assertThat(res.days().getFirst()).isEqualTo(new Day(FROM, null, 40, 5, 0));
        assertThat(res.days().getLast()).isEqualTo(new Day(TO, null, 20, 2, 0));
        assertThat(res.summary()).isEqualTo(new Summary(null, 60, 3.5, 0));
    }

    @Test
    void 수면_기록을_건별로_반환하고_일별_합계와_같은_조회_결과를_쓴다() {
        // 11/3 밤잠 + 같은 날 낮잠 → days에서는 합계, sleeps에서는 2건
        Sleep night = new Sleep(1L, LocalDateTime.of(2026, 11, 2, 23, 30), LocalDateTime.of(2026, 11, 3, 6, 30));
        Sleep nap = new Sleep(1L, LocalDateTime.of(2026, 11, 3, 14, 0), LocalDateTime.of(2026, 11, 3, 14, 40));
        when(sleepRepository.findAllByUserIdAndSleepDateBetweenOrderByBedTimeAsc(eq(1L), eq(FROM), eq(TO)))
                .thenReturn(List.of(night, nap));

        RangeReportResponse res = service.getRange(1L, FROM, TO);

        assertThat(res.sleeps()).containsExactly(
                new SleepPattern(FROM, LocalDateTime.of(2026, 11, 2, 23, 30), LocalDateTime.of(2026, 11, 3, 6, 30), 420),
                new SleepPattern(FROM, LocalDateTime.of(2026, 11, 3, 14, 0), LocalDateTime.of(2026, 11, 3, 14, 40), 40));
        assertThat(res.days().getFirst().sleepMinutes()).isEqualTo(460);
        verify(sleepRepository, times(1)).findAllByUserIdAndSleepDateBetweenOrderByBedTimeAsc(1L, FROM, TO);
    }

    @Test
    void 수면_기록이_없으면_빈_배열() {
        assertThat(service.getRange(1L, FROM, TO).sleeps()).isEmpty();
    }

    @Test
    void 최대_366일까지_조회할_수_있다() {
        LocalDate from = LocalDate.of(2025, 1, 1);

        assertThat(service.getRange(1L, from, from.plusDays(ReportService.MAX_RANGE_DAYS - 1)).days())
                .hasSize(ReportService.MAX_RANGE_DAYS);
    }

    @Test
    void 기간이_366일을_넘으면_INVALID_INPUT이고_DB를_조회하지_않는다() {
        LocalDate from = LocalDate.of(2025, 1, 1);

        assertThatThrownBy(() -> service.getRange(1L, from, from.plusDays(ReportService.MAX_RANGE_DAYS)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT));
        verifyNoInteractions(sleepRepository, studyRepository, conditionRepository, caffeineIntakeRepository);
    }

    @Test
    void 시작일이_종료일보다_늦으면_INVALID_INPUT() {
        assertThatThrownBy(() -> service.getRange(1L, TO, FROM))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT));
    }
}
