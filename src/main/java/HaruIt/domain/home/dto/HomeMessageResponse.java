package HaruIt.domain.home.dto;

import java.time.LocalDate;

public record HomeMessageResponse(
        LocalDate date,
        String message,
        boolean aiGenerated
) {}
