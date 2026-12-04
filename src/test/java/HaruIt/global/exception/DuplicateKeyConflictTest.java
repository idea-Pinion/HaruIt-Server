package HaruIt.global.exception;

import HaruIt.TestcontainersConfig;
import HaruIt.domain.records.dto.request.ConditionCreateRequest;
import HaruIt.domain.records.service.ConditionService;
import HaruIt.domain.timer.dto.TimerStartRequest;
import HaruIt.domain.timer.entity.Timer;
import HaruIt.domain.timer.repository.TimerRepository;
import HaruIt.domain.timer.service.TimerService;
import HaruIt.support.ConcurrentRunner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class DuplicateKeyConflictTest {
    private static final int THREADS = 10;

    @Autowired private TimerService timerService;
    @Autowired private TimerRepository timerRepository;
    @Autowired private ConditionService conditionService;

    @Test
    void 실제_DB의_unique_위반을_DbErrors가_중복키로_판별한다() {
        Long userId = newUserId();
        timerRepository.saveAndFlush(new Timer(userId, "수학", Instant.now()));

        DataIntegrityViolationException e = catchThrowableOfType(DataIntegrityViolationException.class,
                () -> timerRepository.saveAndFlush(new Timer(userId, "영어", Instant.now())));

        assertThat(e).isNotNull();
        assertThat(DbErrors.isDuplicateKey(e)).isTrue();
        assertThat(DbErrors.constraintName(e)).contains("uk_timer_user");
    }

    @Test
    void 타이머를_동시에_시작하면_하나만_성공하고_나머지는_TM001이다() throws Exception {
        Long userId = newUserId();

        List<Throwable> errors = ConcurrentRunner.run(THREADS,
                i -> timerService.start(userId, new TimerStartRequest("수학")));

        assertThat(errors).hasSize(THREADS - 1);
        assertThat(errors).allSatisfy(e -> assertThat(e)
                .isInstanceOfSatisfying(CustomException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(ErrorCode.TIMER_ALREADY_RUNNING)));
        assertThat(timerRepository.existsByUserId(userId)).isTrue();
    }

    @Test
    void 컨디션을_동시에_생성하면_하나만_성공하고_나머지는_R005다() throws Exception {
        Long userId = newUserId();
        LocalDate date = LocalDate.of(2026, 11, 10);

        List<Throwable> errors = ConcurrentRunner.run(THREADS,
                i -> conditionService.create(userId, new ConditionCreateRequest(date, 4, null)));

        assertThat(errors).hasSize(THREADS - 1);
        assertThat(errors).allSatisfy(e -> assertThat(e)
                .isInstanceOfSatisfying(CustomException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(ErrorCode.CONDITION_ALREADY_EXISTS)));
    }

    private static Long newUserId() {
        return ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    }
}
