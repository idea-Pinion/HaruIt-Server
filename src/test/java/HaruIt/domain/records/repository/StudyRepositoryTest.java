package HaruIt.domain.records.repository;

import HaruIt.domain.records.entity.Study;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class StudyRepositoryTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 10);

    @Autowired private StudyRepository studyRepository;

    @Test
    void 같은_날짜의_학습_시간만_합산한다() {
        Long userId = newUserId();
        studyRepository.save(new Study(userId, DATE, "수학", 30));
        studyRepository.save(new Study(userId, DATE, "영어", 20));
        studyRepository.save(new Study(userId, DATE.plusDays(1), "국어", 100));  // 다른 날짜
        studyRepository.save(new Study(newUserId(), DATE, "수학", 100));       // 다른 사용자

        assertThat(studyRepository.sumMinutes(userId, DATE, null)).isEqualTo(50);
    }

    @Test
    void excludeId를_주면_그_기록은_빼고_합산한다() {
        Long userId = newUserId();
        Study math = studyRepository.save(new Study(userId, DATE, "수학", 30));
        studyRepository.save(new Study(userId, DATE, "영어", 20));

        assertThat(studyRepository.sumMinutes(userId, DATE, math.getId())).isEqualTo(20);
    }

    @Test
    void 기록이_없으면_0이다() {
        assertThat(studyRepository.sumMinutes(newUserId(), DATE, null)).isZero();
    }

    private static Long newUserId() {
        return ThreadLocalRandom.current().nextLong(1_000_000_000L, Long.MAX_VALUE);
    }
}
