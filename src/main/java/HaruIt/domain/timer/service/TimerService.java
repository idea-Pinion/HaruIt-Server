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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class TimerService {
    private static final long MAX_MINUTES = 24 * 60;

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
        Timer timer = timerRepository.findWithLockByUserId(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.TIMER_NOT_RUNNING));
        timerRepository.delete(timer);

        long minutes = Math.min(timer.elapsed(clock.instant()).toMinutes(), MAX_MINUTES);
        if (minutes < 1) return Optional.empty();

        LocalDate studyDate = LocalDate.ofInstant(timer.getStartedAt(), clock.getZone());
        Study record = new Study(userId, studyDate, timer.getSubject(), (int) minutes);
        return Optional.of(StudyResponse.from(studyRepository.save(record)));
    }
}
