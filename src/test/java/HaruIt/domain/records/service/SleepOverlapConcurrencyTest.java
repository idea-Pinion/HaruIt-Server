package HaruIt.domain.records.service;

import HaruIt.domain.records.dto.request.SleepRequest;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import HaruIt.support.ConcurrentRunner;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@IntegrationTest
class SleepOverlapConcurrencyTest {
    private static final LocalDateTime BED = LocalDateTime.of(2026, 11, 10, 23, 0);
    private static final LocalDateTime WAKE = LocalDateTime.of(2026, 11, 11, 6, 0);
    private static final int THREADS = 5;

    @Autowired private SleepService sleepService;
    @Autowired private SleepRepository sleepRepository;
    @Autowired private UserRepository userRepository;

    @Test
    void 겹치는_수면_기록을_동시에_등록하면_하나만_저장된다() throws Exception {
        User user = saveUser();

        // 10분씩 어긋나지만 모두 서로 겹치는 구간
        List<Throwable> errors = ConcurrentRunner.run(THREADS,
                i -> sleepService.create(user.getId(),
                        new SleepRequest(BED.plusMinutes(i * 10L), WAKE.plusMinutes(i * 10L))));

        assertThat(errors).hasSize(THREADS - 1);
        assertThat(errors).allSatisfy(e -> assertThat(e)
                .isInstanceOfSatisfying(CustomException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(ErrorCode.SLEEP_RECORD_OVERLAP)));
        assertThat(sleepsOf(user)).hasSize(1);
    }

    @Test
    void 서로_다른_기록을_동시에_같은_시간으로_수정해도_하나만_반영된다() throws Exception {
        User user = saveUser();
        List<Long> ids = List.of(
                sleepRepository.save(new Sleep(user.getId(), BED.minusDays(2), WAKE.minusDays(2))).getId(),
                sleepRepository.save(new Sleep(user.getId(), BED.minusDays(1), WAKE.minusDays(1))).getId());

        List<Throwable> errors = ConcurrentRunner.run(ids.size(),
                i -> sleepService.update(user.getId(), ids.get(i), new SleepRequest(BED, WAKE)));

        assertThat(errors).singleElement()
                .isInstanceOfSatisfying(CustomException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(ErrorCode.SLEEP_RECORD_OVERLAP));
        assertThat(sleepsOf(user)).filteredOn(s -> s.getBedTime().equals(BED)).hasSize(1);
    }

    @Test
    void 존재하지_않는_사용자는_기록할_수_없다() {
        Long unknownUserId = ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);

        assertThatThrownBy(() -> sleepService.create(unknownUserId, new SleepRequest(BED, WAKE)))
                .isInstanceOfSatisfying(CustomException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND));
    }

    private List<Sleep> sleepsOf(User user) {
        LocalDate from = WAKE.toLocalDate().minusDays(3);
        return sleepRepository.findAllByUserIdAndSleepDateBetweenOrderByBedTimeAsc(user.getId(), from, from.plusDays(6));
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", "encoded-password", "유저" + unique));
    }
}
