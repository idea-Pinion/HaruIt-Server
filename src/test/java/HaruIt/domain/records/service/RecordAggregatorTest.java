package HaruIt.domain.records.service;

import HaruIt.domain.records.dto.DailyRecords;
import HaruIt.domain.records.entity.CaffeineIntake;
import HaruIt.domain.records.entity.CaffeineItem;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.CaffeineIntakeRepository;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.records.repository.StudyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecordAggregatorTest {
    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 30);

    private SleepRepository sleepRepository;
    private StudyRepository studyRepository;
    private ConditionRepository conditionRepository;
    private CaffeineIntakeRepository caffeineIntakeRepository;
    private RecordAggregator aggregator;

    @BeforeEach
    void setUp() {
        sleepRepository = mock(SleepRepository.class);
        studyRepository = mock(StudyRepository.class);
        conditionRepository = mock(ConditionRepository.class);
        caffeineIntakeRepository = mock(CaffeineIntakeRepository.class);
        aggregator = new RecordAggregator(sleepRepository, studyRepository,
                conditionRepository, caffeineIntakeRepository);
    }

    @Test
    void 같은_날의_여러_기록은_합산한다() {
        LocalDate d10 = LocalDate.of(2026, 11, 10);
        when(studyRepository.findAllByUserIdAndStudyDateBetweenOrderByStudyDateAscIdAsc(eq(1L), any(), any()))
                .thenReturn(List.of(new Study(1L, d10, "수학", 30), new Study(1L, d10, "영어", 20)));
        when(sleepRepository.findAllByUserIdAndSleepDateBetweenOrderByBedTimeAsc(eq(1L), any(), any()))
                .thenReturn(List.of(
                        new Sleep(1L, d10.atTime(0, 0), d10.atTime(6, 0)),     // 360분
                        new Sleep(1L, d10.atTime(13, 0), d10.atTime(14, 0)))); // 낮잠 60분

        DailyRecords records = aggregator.aggregate(1L, FROM, TO);

        assertThat(records.studyOn(d10)).isEqualTo(50);
        assertThat(records.sleepOn(d10)).isEqualTo(420);
    }

    @Test
    void 기록이_없는_날은_수면_컨디션은_null_학습_카페인은_0을_반환한다() {
        DailyRecords records = aggregator.aggregate(1L, FROM, TO);
        LocalDate empty = LocalDate.of(2026, 11, 15);

        assertThat(records.sleepOn(empty)).isNull();
        assertThat(records.conditionOn(empty)).isNull();
        assertThat(records.studyOn(empty)).isZero();
        assertThat(records.caffeineOn(empty)).isZero();
    }

    @Test
    void 카페인은_섭취_시각의_날짜로_집계하고_마지막_날_자정_전까지_조회한다() {
        CaffeineItem americano = CaffeineItem.preset("아메리카노", 150);
        when(caffeineIntakeRepository.findAllByUserIdAndIntakeAtGreaterThanEqualAndIntakeAtLessThanOrderByIntakeAtAsc(eq(1L), any(), any()))
                .thenReturn(List.of(
                        new CaffeineIntake(1L, americano, TO.atTime(23, 59)),
                        new CaffeineIntake(1L, americano, TO.atTime(9, 0))));

        DailyRecords records = aggregator.aggregate(1L, FROM, TO);

        assertThat(records.caffeineOn(TO)).isEqualTo(300);
        verify(caffeineIntakeRepository).findAllByUserIdAndIntakeAtGreaterThanEqualAndIntakeAtLessThanOrderByIntakeAtAsc(
                1L, LocalDateTime.of(2026, 11, 1, 0, 0), LocalDateTime.of(2026, 12, 1, 0, 0));
    }

    @Test
    void 반환된_집계_결과는_수정할_수_없다() {
        DailyRecords records = aggregator.aggregate(1L, FROM, TO);

        assertThatThrownBy(() -> records.studyMinutes().put(FROM, 10))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
