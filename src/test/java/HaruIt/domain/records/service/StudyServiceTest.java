package HaruIt.domain.records.service;

import HaruIt.domain.records.dto.request.StudyRequest;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudyServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);
    private static final LocalDate DATE = TODAY.minusDays(1);
    private static final Long USER_ID = 1L;
    private static final Long RECORD_ID = 10L;

    private StudyRepository repository;
    private StudyService service;

    @BeforeEach
    void setUp() {
        repository = mock(StudyRepository.class);
        service = new StudyService(repository, Clock.fixed(TODAY.atStartOfDay(ZONE).toInstant(), ZONE));
        when(repository.save(any(Study.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repository.lockUserForDailyLimit(any())).thenReturn(Optional.of(1L));
    }

    @Test
    void 하루_합계가_1440분을_넘으면_기록할_수_없다() {
        when(repository.sumMinutes(USER_ID, DATE, null)).thenReturn(1400);

        assertThatThrownBy(() -> service.create(USER_ID, new StudyRequest(DATE, "수학", 41)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.STUDY_DAILY_LIMIT_EXCEEDED));
        verify(repository, never()).save(any());
    }

    @Test
    void 하루_합계가_정확히_1440분이면_기록할_수_있다() {
        when(repository.sumMinutes(USER_ID, DATE, null)).thenReturn(1400);

        assertThat(service.create(USER_ID, new StudyRequest(DATE, "수학", 40)).minutes()).isEqualTo(40);
    }

    @Test
    void 수정할_때는_자기_자신을_빼고_합계를_계산한다() {
        Study record = existing(DATE, 600);
        // 자기 자신(600분)을 뺀 나머지 합계 800분 + 수정 후 640분 = 1440분 → 허용
        when(repository.sumMinutes(USER_ID, DATE, RECORD_ID)).thenReturn(800);

        service.update(USER_ID, RECORD_ID, new StudyRequest(DATE, "수학", 640));

        assertThat(record.getMinutes()).isEqualTo(640);
        verify(repository).sumMinutes(USER_ID, DATE, RECORD_ID);
    }

    @Test
    void 수정으로_하루_합계가_1440분을_넘으면_수정할_수_없다() {
        Study record = existing(DATE, 600);
        when(repository.sumMinutes(USER_ID, DATE, RECORD_ID)).thenReturn(800);

        assertThatThrownBy(() -> service.update(USER_ID, RECORD_ID, new StudyRequest(DATE, "수학", 641)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.STUDY_DAILY_LIMIT_EXCEEDED));
        assertThat(record.getMinutes()).isEqualTo(600);
    }

    @Test
    void 날짜를_바꿔_수정하면_바뀐_날짜의_합계로_검사한다() {
        existing(DATE, 600);
        LocalDate otherDay = DATE.minusDays(1);
        when(repository.sumMinutes(USER_ID, otherDay, RECORD_ID)).thenReturn(1000);

        assertThatThrownBy(() -> service.update(USER_ID, RECORD_ID, new StudyRequest(otherDay, "수학", 600)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.STUDY_DAILY_LIMIT_EXCEEDED));
    }

    private Study existing(LocalDate date, int minutes) {
        Study record = new Study(USER_ID, date, "수학", minutes);
        ReflectionTestUtils.setField(record, "id", RECORD_ID);
        when(repository.findByIdAndUserId(RECORD_ID, USER_ID)).thenReturn(Optional.of(record));
        return record;
    }
}
