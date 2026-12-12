package HaruIt.domain.report.controller;

import HaruIt.domain.report.dto.LifetimeSummaryResponse;
import HaruIt.domain.report.dto.RangeReportResponse;
import HaruIt.domain.report.dto.WeeklyCommentResponse;
import HaruIt.domain.report.dto.WeeklyReportResponse;
import HaruIt.domain.report.service.ReportService;
import HaruIt.domain.report.service.WeeklyCommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/report")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reportService;
    private final WeeklyCommentService weeklyCommentService;

    @GetMapping("/weekly")
    public WeeklyReportResponse getWeekly(@AuthenticationPrincipal Long userId,
                                          @RequestParam(required = false)
                                          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                          LocalDate weekStart) {
        return reportService.getWeekly(userId, weekStart);
    }

    @GetMapping("/weekly/comment")
    public WeeklyCommentResponse getWeeklyComment(@AuthenticationPrincipal Long userId,
                                                  @RequestParam(required = false)
                                                  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                                  LocalDate weekStart) {
        return weeklyCommentService.getComment(userId, weekStart);
    }

    @GetMapping("/range")
    public RangeReportResponse getRange(@AuthenticationPrincipal Long userId,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                        LocalDate from,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                        LocalDate to) {
        return reportService.getRange(userId, from, to);
    }

    @GetMapping("/lifetime")
    public LifetimeSummaryResponse getLifetime(@AuthenticationPrincipal Long userId) {
        return reportService.getLifetime(userId);
    }
}
