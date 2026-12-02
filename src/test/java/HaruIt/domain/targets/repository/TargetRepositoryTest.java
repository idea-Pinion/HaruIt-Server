package HaruIt.domain.targets.repository;

import HaruIt.TestcontainersConfig;
import HaruIt.domain.targets.entity.Target;
import HaruIt.global.config.JpaAuditingConfig;
import HaruIt.global.config.TimeConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, JpaAuditingConfig.class, TimeConfig.class})
class TargetRepositoryTest {
    private static final LocalDate FROM = LocalDate.of(2026, 11, 1);
    private static final LocalDate TO = LocalDate.of(2026, 11, 30);

    @Autowired
    TargetRepository targetRepository;

    @Test
    void 기간과_겹치는_목표만_조회한다() {
        Target ongoing    = save(LocalDate.of(2026, 10, 1), null);
        Target startsOnTo = save(TO, null);
        save(LocalDate.of(2026, 10, 1), FROM);
        Target endsOn2nd  = save(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 2));
        save(TO.plusDays(1), null);

        assertThat(targetRepository.findAllActiveBetween(1L, FROM, TO))
                .extracting(Target::getId)
                .containsExactly(ongoing.getId(), startsOnTo.getId(), endsOn2nd.getId());
    }

    private Target save(LocalDate start, LocalDate end) {
        Target t = new Target(1L, "목표", start);
        if (end != null) t.end(end);
        return targetRepository.saveAndFlush(t);
    }
}
