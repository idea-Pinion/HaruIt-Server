package HaruIt.domain.calendar.controller;

import HaruIt.domain.calendar.dto.MonthlyCalendarResponse;
import HaruIt.domain.calendar.service.CalendarService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;

@RestController
@RequestMapping("/calendar")
@RequiredArgsConstructor
public class CalendarController {
    private final CalendarService calendarService;

    @GetMapping("/monthly")
    public MonthlyCalendarResponse getMonthly(@AuthenticationPrincipal Long userId,
                                              @RequestParam(required = false) YearMonth month) {
        return calendarService.getMonthly(userId, month);
    }
}
