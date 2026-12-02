package HaruIt.domain.users.service;

import HaruIt.TestcontainersConfig;
import HaruIt.domain.records.entity.CaffeineIntake;
import HaruIt.domain.records.entity.CaffeineItem;
import HaruIt.domain.records.entity.Condition;
import HaruIt.domain.records.entity.Sleep;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.CaffeineIntakeRepository;
import HaruIt.domain.records.repository.CaffeineItemRepository;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.domain.records.repository.SleepRepository;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.targets.entity.Target;
import HaruIt.domain.targets.entity.TargetCheck;
import HaruIt.domain.targets.repository.TargetCheckRepository;
import HaruIt.domain.targets.repository.TargetRepository;
import HaruIt.domain.timer.entity.Timer;
import HaruIt.domain.timer.repository.TimerRepository;
import HaruIt.domain.users.entity.Device;
import HaruIt.domain.users.entity.Platform;
import HaruIt.domain.users.entity.User;
import HaruIt.domain.users.repository.DeviceRepository;
import HaruIt.domain.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 회원 탈퇴 시 사용자 데이터 전체 삭제 검증 (#12)
 * - 실제 MySQL(Testcontainers)에서 bulk delete 쿼리와 이벤트 리스너가 한 트랜잭션으로 동작하는지 확인한다.
 * - 테스트 클래스에 @Transactional을 걸지 않는다: withdraw()가 실제로 커밋된 결과를 검증해야 하기 때문.
 *   대신 매 테스트마다 email/token을 UUID로 만들어 테스트 간 데이터 충돌을 피한다.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class UserWithdrawTest {
    private static final LocalDate DATE = LocalDate.of(2026, 11, 10);

    private List<String> userTables() {
        return jdbcTemplate.queryForList("""
            select table_name from information_schema.columns
            where table_schema = database() and column_name = 'user_id'
            """, String.class);
    }

    @Autowired private UserService userService;
    @Autowired private UserRepository userRepository;
    @Autowired private DeviceRepository deviceRepository;
    @Autowired private SleepRepository sleepRepository;
    @Autowired private StudyRepository studyRepository;
    @Autowired private ConditionRepository conditionRepository;
    @Autowired private CaffeineItemRepository caffeineItemRepository;
    @Autowired private CaffeineIntakeRepository caffeineIntakeRepository;
    @Autowired private TargetRepository targetRepository;
    @Autowired private TargetCheckRepository targetCheckRepository;
    @Autowired private TimerRepository timerRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Test
    void 탈퇴하면_해당_사용자의_모든_데이터가_삭제된다() {
        User user = saveUser();
        Long targetId = saveAllData(user);
        // 사전 조건: 모든 테이블에 데이터가 실제로 들어갔는지 확인
        userTables().forEach(table -> assertThat(countByUser(table, user.getId())).as(table).isPositive());
        assertThat(countChecks(targetId)).isPositive();

        userService.withdraw(user.getId());

        userTables().forEach(table -> assertThat(countByUser(table, user.getId())).as(table).isZero());
        assertThat(countChecks(targetId)).as("target_check").isZero();
        assertThat(userRepository.existsById(user.getId())).isFalse();
    }

    @Test
    void 탈퇴해도_다른_사용자의_데이터와_기본_음료는_유지된다() {
        User user = saveUser();
        User other = saveUser();
        saveAllData(user);
        Long otherTargetId = saveAllData(other);
        long presetsBefore = countPresets();

        userService.withdraw(user.getId());

        userTables().forEach(table -> assertThat(countByUser(table, other.getId())).as(table).isPositive());
        assertThat(countChecks(otherTargetId)).as("target_check").isPositive();
        assertThat(userRepository.existsById(other.getId())).isTrue();
        assertThat(countPresets()).isEqualTo(presetsBefore).isPositive();
    }

    private User saveUser() {
        String unique = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.save(new User(unique + "@haruit.test", "encoded-password", "유저" + unique));
    }

    /** 사용자 소유 데이터를 테이블마다 1건 이상 저장하고, 체크 검증용 targetId를 반환한다. */
    private Long saveAllData(User user) {
        Long userId = user.getId();

        deviceRepository.save(new Device(user, UUID.randomUUID().toString(), Platform.ANDROID, LocalDateTime.now()));

        sleepRepository.save(new Sleep(userId, DATE.minusDays(1).atTime(23, 0), DATE.atTime(7, 0)));
        studyRepository.save(new Study(userId, DATE, "수학", 30));
        conditionRepository.save(new Condition(userId, DATE, 4, "좋음"));

        CaffeineItem myDrink = caffeineItemRepository.save(CaffeineItem.custom(userId, "내 커피", 120));
        caffeineIntakeRepository.save(new CaffeineIntake(userId, myDrink, DATE.atTime(9, 0)));

        Target target = targetRepository.save(new Target(userId, "물 2L 마시기", DATE.minusDays(5)));
        targetCheckRepository.save(new TargetCheck(target.getId(), DATE.minusDays(1)));
        targetCheckRepository.save(new TargetCheck(target.getId(), DATE));

        timerRepository.save(new Timer(userId, "영어", Instant.now()));

        return target.getId();
    }

    private long countByUser(String table, Long userId) {
        return jdbcTemplate.queryForObject(
                "select count(*) from " + table + " where user_id = ?", Long.class, userId);
    }

    private long countChecks(Long targetId) {
        return jdbcTemplate.queryForObject(
                "select count(*) from target_check where target_id = ?", Long.class, targetId);
    }

    private long countPresets() {
        return jdbcTemplate.queryForObject(
                "select count(*) from caffeine_item where user_id is null", Long.class);
    }
}
