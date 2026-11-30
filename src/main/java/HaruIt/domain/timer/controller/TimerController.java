package HaruIt.domain.timer.controller;

import HaruIt.domain.records.dto.response.StudyResponse;
import HaruIt.domain.timer.dto.TimerResponse;
import HaruIt.domain.timer.dto.TimerStartRequest;
import HaruIt.domain.timer.service.TimerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/timer")
@RequiredArgsConstructor
public class TimerController {
    private final TimerService timerService;

    @GetMapping
    public TimerResponse get(@AuthenticationPrincipal Long userId) {
        return timerService.get(userId);
    }

    @PostMapping("/start")
    @ResponseStatus(HttpStatus.CREATED)
    public TimerResponse start(@AuthenticationPrincipal Long userId,
                               @RequestBody @Valid TimerStartRequest req) {
        return timerService.start(userId, req);
    }

    @PostMapping("/stop")
    public ResponseEntity<StudyResponse> stop(@AuthenticationPrincipal Long userId) {
        return timerService.stop(userId)
                .map(r -> ResponseEntity.status(HttpStatus.CREATED).body(r))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
