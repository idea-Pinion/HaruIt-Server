package HaruIt.domain.records.service;

import HaruIt.domain.records.repository.CaffeineIntakeRepository;
import HaruIt.domain.records.repository.CaffeineItemRepository;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.users.service.UserLock;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class WeeklyQueryValidationTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);

    private SleepRepository sleepRepository;
    private StudyRepository studyRepository;
    private ConditionRepository conditionRepository;
    private CaffeineIntakeRepository caffeineIntakeRepository;
    private SleepService sleepService;
    private StudyService studyService;
    private ConditionService conditionService;
    private CaffeineService caffeineService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(MONDAY.atStartOfDay(ZONE).toInstant(), ZONE);
        sleepRepository = mock(SleepRepository.class);
        studyRepository = mock(StudyRepository.class);
        conditionRepository = mock(ConditionRepository.class);
        caffeineIntakeRepository = mock(CaffeineIntakeRepository.class);
        sleepService = new SleepService(sleepRepository, mock(UserLock.class), clock);
        studyService = new StudyService(studyRepository, mock(UserLock.class), clock);
        conditionService = new ConditionService(conditionRepository, clock);
        caffeineService = new CaffeineService(mock(CaffeineItemRepository.class), caffeineIntakeRepository, clock);
    }

    @Test
    void 월요일이_아니면_모든_주간_조회가_INVALID_INPUT이고_DB를_조회하지_않는다() {
        Map<String, ThrowingCallable> calls = Map.of(
                "sleep", () -> sleepService.getWeek(1L, TUESDAY),
                "study", () -> studyService.getWeek(1L, TUESDAY),
                "condition", () -> conditionService.getWeek(1L, TUESDAY),
                "caffeine", () -> caffeineService.getWeek(1L, TUESDAY));

        calls.forEach((name, call) -> assertThatThrownBy(call)
                .as(name)
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT)));
        verifyNoInteractions(sleepRepository, studyRepository, conditionRepository, caffeineIntakeRepository);
    }

    @Test
    void 월요일이면_모든_주간_조회가_정상_동작한다() {
        assertThatCode(() -> {
            sleepService.getWeek(1L, MONDAY);
            studyService.getWeek(1L, MONDAY);
            conditionService.getWeek(1L, MONDAY);
            caffeineService.getWeek(1L, MONDAY);
        }).doesNotThrowAnyException();
    }
}
