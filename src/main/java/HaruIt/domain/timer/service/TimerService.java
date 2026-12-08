package HaruIt.domain.timer.service;

import HaruIt.domain.records.dto.response.StudyResponse;
import HaruIt.domain.records.entity.Study;
import HaruIt.domain.records.repository.StudyRepository;
import HaruIt.domain.timer.dto.TimerResponse;
import HaruIt.domain.timer.dto.TimerStartRequest;
import HaruIt.domain.timer.entity.Timer;
import HaruIt.domain.timer.repository.TimerRepository;
import HaruIt.global.exception.CustomException;
import HaruIt.global.exception.DbErrors;
import HaruIt.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TimerService {
    private static final Duration MAX_SESSION = Duration.ofHours(12);

    private final TimerRepository timerRepository;
    private final StudyRepository studyRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public TimerResponse get(Long userId) {
        return timerRepository.findByUserId(userId)
                .map(t -> TimerResponse.of(t, clock))
                .orElse(TimerResponse.IDLE);
    }

    public TimerResponse start(Long userId, TimerStartRequest req) {
        if (timerRepository.existsByUserId(userId))
            throw new CustomException(ErrorCode.TIMER_ALREADY_RUNNING);
        try {
            Timer saved = timerRepository.saveAndFlush(new Timer(userId, req.subject(), clock.instant()));
            return TimerResponse.of(saved, clock);
        } catch (DataIntegrityViolationException e) {
            if (DbErrors.isDuplicateKey(e)) throw new CustomException(ErrorCode.TIMER_ALREADY_RUNNING);
            throw e;
        }
    }

    public Optional<StudyResponse> stop(Long userId) {
        studyRepository.lockUserForDailyLimit(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
        Timer timer = timerRepository.findWithLockByUserId(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.TIMER_NOT_RUNNING));
        timerRepository.delete(timer);

        Duration elapsed = timer.elapsed(clock.instant());
        if (elapsed.compareTo(MAX_SESSION) > 0) {
            log.info("[timer] 최대 세션 초과로 기록 없이 종료 userId={}, elapsed={}", userId, elapsed);
            return Optional.empty();
        }

        long minutes = elapsed.toMinutes();
        if (minutes < 1) return Optional.empty();

        LocalDate studyDate = LocalDate.ofInstant(timer.getStartedAt(), clock.getZone());

        int remaining = Study.MAX_MINUTES_PER_DAY - studyRepository.sumMinutes(userId, studyDate, null);
        if (remaining <= 0) {
            log.info("[timer] 하루 학습 상한 도달로 기록 없이 종료 userId={}, date={}", userId, studyDate);
            return Optional.empty();
        }
        int recordMinutes = (int) Math.min(minutes, remaining);
        if (recordMinutes < minutes)
            log.info("[timer] 하루 학습 상한으로 기록 시간 조정 userId={}, date={}, {}분 → {}분",
                    userId, studyDate, minutes, recordMinutes);

        Study record = new Study(userId, studyDate, timer.getSubject(), recordMinutes);
        return Optional.of(StudyResponse.from(studyRepository.save(record)));
    }
}
