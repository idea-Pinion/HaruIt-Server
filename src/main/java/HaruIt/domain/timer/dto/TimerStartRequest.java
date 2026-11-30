package HaruIt.domain.timer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TimerStartRequest(
        @NotBlank
        @Size(max = 30)
        String subject
) {
}
