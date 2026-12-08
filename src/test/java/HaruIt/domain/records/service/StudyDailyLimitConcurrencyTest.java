package HaruIt.domain.records.service;

import HaruIt.domain.records.dto.request.StudyRequest;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import HaruIt.support.ConcurrentRunner;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class StudyDailyLimitConcurrencyTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 10);
    private static final int THREADS = 5;

    @Autowired private StudyService studyService;
    @Autowired private StudyRepository studyRepository;
    @Autowired private UserRepository userRepository;

    @Test
    void 동시에_기록해도_하루_합계가_1440분을_넘지_않는다() throws Exception {
        User user = saveUser();
        studyRepository.save(new Study(user.getId(), DATE, "수학", 1000));

        List<Throwable> errors = ConcurrentRunner.run(THREADS,
                i -> studyService.create(user.getId(), new StudyRequest(DATE, "영어", 400)));

        assertThat(errors).hasSize(THREADS - 1);
        assertThat(errors).allSatisfy(e -> assertThat(e)
                .isInstanceOfSatisfying(CustomException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(ErrorCode.STUDY_DAILY_LIMIT_EXCEEDED)));
        assertThat(studyRepository.sumMinutes(user.getId(), DATE, null)).isEqualTo(1400);
    }

    @Test
    void 동시에_수정해도_하루_합계가_1440분을_넘지_않는다() throws Exception {
        User user = saveUser();
        studyRepository.save(new Study(user.getId(), DATE, "수학", 1000));
        List<Long> ids = List.of(
                studyRepository.save(new Study(user.getId(), DATE, "영어", 10)).getId(),
                studyRepository.save(new Study(user.getId(), DATE, "국어", 10)).getId());

        List<Throwable> errors = ConcurrentRunner.run(ids.size(),
                i -> studyService.update(user.getId(), ids.get(i), new StudyRequest(DATE, "과목" + i, 400)));

        assertThat(errors).hasSize(1);
        assertThat(studyRepository.sumMinutes(user.getId(), DATE, null)).isLessThanOrEqualTo(1440);
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", "encoded-password", "유저" + unique));
    }
}
