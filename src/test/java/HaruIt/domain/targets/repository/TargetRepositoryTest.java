package HaruIt.domain.targets.repository;

import HaruIt.domain.targets.entity.Target;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
@Transactional  // 테스트 후 롤백 (@DataJpaTest와 같은 격리)
class TargetRepositoryTest {
    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 30);

    // 다른 통합 테스트와 DB를 공유하므로 겹치지 않는 userId 사용
    private final Long userId = ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);

    @Autowired
    TargetRepository targetRepository;

    @Test
    void 기간과_겹치는_목표만_조회한다() {
        Target ongoing    = save(LocalDate.of(2026, 10, 1), null);
        Target startsOnTo = save(TO, null);
        save(LocalDate.of(2026, 10, 1), FROM);
        Target endsOn2nd  = save(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 2));
        save(TO.plusDays(1), null);

        assertThat(targetRepository.findAllActiveBetween(userId, FROM, TO))
                .extracting(Target::getId)
                .containsExactly(ongoing.getId(), startsOnTo.getId(), endsOn2nd.getId());
    }

    private Target save(LocalDate start, LocalDate end) {
        Target t = new Target(userId, "목표", start);
        if (end != null) t.end(end);
        return targetRepository.saveAndFlush(t);
    }
}
