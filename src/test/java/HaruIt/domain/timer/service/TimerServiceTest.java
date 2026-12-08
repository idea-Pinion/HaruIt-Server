package HaruIt.domain.timer.service;

import HaruIt.domain.records.dto.response.StudyResponse;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.timer.dto.TimerStartRequest;
import HaruIt.domain.timer.entity.Timer;
import HaruIt.domain.timer.repository.TimerRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLIntegrityConstraintViolationException;
import java.time.*;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TimerServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");
    private static final Instant NOW = LocalDateTime.of(2026, 11, 30, 1, 0).atZone(ZONE).toInstant();
    private static final Long USER_ID = 1L;

    private TimerRepository timerRepository;
    private StudyRepository studyRepository;
    private TimerService service;

    @BeforeEach
    void setUp() {
        timerRepository = mock(TimerRepository.class);
        studyRepository = mock(StudyRepository.class);
        service = new TimerService(timerRepository, studyRepository, Clock.fixed(NOW, ZONE));
        when(studyRepository.save(any(Study.class))).thenAnswer(inv -> inv.getArgument(0));
        when(studyRepository.lockUserForDailyLimit(any())).thenReturn(Optional.of(1L));
    }

    @Test
    void 동시_시작으로_중복키가_나면_TM001로_변환한다() {
        when(timerRepository.existsByUserId(USER_ID)).thenReturn(false);
        when(timerRepository.saveAndFlush(any(Timer.class))).thenThrow(
                new DataIntegrityViolationException("test",
                        new SQLIntegrityConstraintViolationException("test", "23000", 1062)));

        assertThatThrownBy(() -> service.start(USER_ID, new TimerStartRequest("수학")))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.TIMER_ALREADY_RUNNING));
    }

    @Test
    void 실행_중인_타이머가_없으면_TM002를_던진다() {
        when(timerRepository.findWithLockByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.stop(USER_ID))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.TIMER_NOT_RUNNING));
    }

    @Test
    void 일분_미만이면_기록하지_않고_타이머만_삭제한다() {
        Timer timer = runningFor(Duration.ofSeconds(59));

        assertThat(service.stop(USER_ID)).isEmpty();
        verify(timerRepository).delete(timer);
        verify(studyRepository, never()).save(any());
    }

    @Test
    void 자정을_넘겨도_시작일_기준으로_기록한다() {
        runningFor(Duration.ofMinutes(90));

        StudyResponse res = service.stop(USER_ID).orElseThrow();

        assertThat(res.studyDate()).isEqualTo(LocalDate.of(2026, 11, 29));
        assertThat(res.minutes()).isEqualTo(90);
        assertThat(res.subject()).isEqualTo("수학");
    }

    @Test
    void 정확히_12시간이면_기록한다() {
        runningFor(Duration.ofHours(12));

        assertThat(service.stop(USER_ID)).hasValueSatisfying(r -> assertThat(r.minutes()).isEqualTo(720));
    }

    @Test
    void 최대_세션을_넘긴_방치_타이머는_기록하지_않는다() {
        Timer timer = runningFor(Duration.ofHours(12).plusMinutes(1));

        assertThat(service.stop(USER_ID)).isEmpty();
        verify(timerRepository).delete(timer);
        verify(studyRepository, never()).save(any());
    }

    @Test
    void 하루_상한을_넘으면_남은_시간만_기록한다() {
        runningFor(Duration.ofMinutes(90));
        when(studyRepository.sumMinutes(USER_ID, LocalDate.of(2026, 11, 29), null)).thenReturn(1400);

        assertThat(service.stop(USER_ID)).hasValueSatisfying(r -> assertThat(r.minutes()).isEqualTo(40));
    }

    @Test
    void 하루_상한에_이미_도달했으면_기록하지_않고_타이머만_삭제한다() {
        Timer timer = runningFor(Duration.ofMinutes(90));
        when(studyRepository.sumMinutes(USER_ID, LocalDate.of(2026, 11, 29), null)).thenReturn(1440);

        assertThat(service.stop(USER_ID)).isEmpty();
        verify(timerRepository).delete(timer);
        verify(studyRepository, never()).save(any());
    }

    private Timer runningFor(Duration elapsed) {
        Timer timer = new Timer(USER_ID, "수학", NOW.minus(elapsed));
        when(timerRepository.findWithLockByUserId(USER_ID)).thenReturn(Optional.of(timer));
        return timer;
    }
}
