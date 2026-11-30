package HaruIt.domain.records.service;

import HaruIt.domain.records.dto.request.ConditionCreateRequest;
import HaruIt.domain.records.repository.ConditionRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ConditionServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    private ConditionRepository repository;
    private ConditionService service;

    @BeforeEach
    void setUp() {
        repository = mock(ConditionRepository.class);
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE);
        service = new ConditionService(repository, clock);
    }

    @Test
    void 동시_생성으로_중복키가_나면_R005로_변환한다() {
        when(repository.existsByUserIdAndRecordDate(1L, TODAY)).thenReturn(false);
        when(repository.saveAndFlush(any())).thenThrow(violation(1062)); // 중복 키

        assertThatThrownBy(() -> service.create(1L, new ConditionCreateRequest(TODAY, 3, null)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CONDITION_ALREADY_EXISTS));
    }

    @Test
    void 중복키가_아닌_무결성_위반은_그대로_던진다() {
        when(repository.existsByUserIdAndRecordDate(1L, TODAY)).thenReturn(false);
        when(repository.saveAndFlush(any())).thenThrow(violation(1048)); // NOT NULL 위반

        assertThatThrownBy(() -> service.create(1L, new ConditionCreateRequest(TODAY, 3, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static DataIntegrityViolationException violation(int mysqlErrorCode) {
        return new DataIntegrityViolationException("test",
                new SQLIntegrityConstraintViolationException("test", "23000", mysqlErrorCode));
    }
}