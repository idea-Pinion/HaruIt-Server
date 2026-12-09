package HaruIt.domain.users.service;

import HaruIt.domain.records.dto.request.StudyRequest;
import HaruIt.domain.records.service.StudyService;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.UserRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import HaruIt.support.ConcurrentRunner;
import HaruIt.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class UserWithdrawConcurrencyTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 10);

    @Autowired private UserService userService;
    @Autowired private StudyService studyService;
    @Autowired private UserRepository userRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void 탈퇴와_기록_작성이_동시에_와도_교착_상태나_고아_데이터가_없다() throws Exception {
        User user = saveUser();

        List<Throwable> errors = ConcurrentRunner.run(5, i -> {
            if (i == 0) userService.withdraw(user.getId());
            else studyService.create(user.getId(), new StudyRequest(DATE, "과목" + i, 10));
        });

        // 탈퇴보다 늦은 기록 작성만 USER_NOT_FOUND로 실패해야 한다 (교착 상태로 인한 DB 예외가 없어야 함)
        assertThat(errors).allSatisfy(e -> assertThat(e)
                .isInstanceOfSatisfying(CustomException.class,
                        ce -> assertThat(ce.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND)));
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from study where user_id = ?", Long.class, user.getId())).isZero();
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", "encoded-password", "유저" + unique));
    }
}
