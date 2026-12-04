package HaruIt.domain.records.service;

import HaruIt.TestcontainersConfig;
import HaruIt.domain.records.entity.Condition;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import HaruIt.support.ConcurrentRunner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class ConditionUpsertConcurrencyTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 10);

    @Autowired private ConditionService conditionService;
    @Autowired private ConditionRepository conditionRepository;

    @Test
    void 같은_날짜에_동시에_upsert해도_모두_성공하고_한_건만_저장된다() throws Exception {
        Long userId = newUserId();

        List<Throwable> errors = ConcurrentRunner.run(10,
                i -> conditionService.upsert(userId, DATE, (i % 5) + 1, "메모" + i));

        assertThat(errors).isEmpty();
        assertThat(conditions(userId)).hasSize(1);
    }

    @Test
    void 기록이_없으면_새로_만든다() {
        Long userId = newUserId();

        conditionService.upsert(userId, DATE, 4, "좋음");

        Condition saved = conditions(userId).getFirst();
        assertThat(saved.getScore()).isEqualTo(4);
        assertThat(saved.getMemo()).isEqualTo("좋음");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void memo가_null이면_점수만_바꾸고_기존_메모는_유지한다() {
        Long userId = newUserId();
        conditionService.upsert(userId, DATE, 3, "첫 메모");

        conditionService.upsert(userId, DATE, 5, null);

        Condition saved = conditions(userId).getFirst();
        assertThat(saved.getScore()).isEqualTo(5);
        assertThat(saved.getMemo()).isEqualTo("첫 메모");
    }

    @Test
    void memo가_빈_문자열이면_메모를_삭제한다() {
        Long userId = newUserId();
        conditionService.upsert(userId, DATE, 3, "첫 메모");

        conditionService.upsert(userId, DATE, 3, "  ");

        assertThat(conditions(userId).getFirst().getMemo()).isNull();
    }

    @Test
    void 점수가_범위를_벗어나면_저장하지_않는다() {
        Long userId = newUserId();

        assertThatThrownBy(() -> conditionService.upsert(userId, DATE, 6, null))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT));
        assertThat(conditions(userId)).isEmpty();
    }

    private List<Condition> conditions(Long userId) {
        return conditionRepository.findAllByUserIdAndRecordDateBetweenOrderByRecordDateAsc(userId, DATE, DATE);
    }

    private static Long newUserId() {
        return ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    }
}
