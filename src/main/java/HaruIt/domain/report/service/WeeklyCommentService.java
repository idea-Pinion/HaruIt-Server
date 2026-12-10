package HaruIt.domain.report.service;

import HaruIt.domain.report.dto.WeeklyCommentResponse;
import HaruIt.domain.report.dto.WeeklyReportResponse;
import HaruIt.domain.report.entity.WeeklyReportComment;
import HaruIt.domain.report.repository.WeeklyReportCommentRepository;
import HaruIt.global.ai.AiClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class WeeklyCommentService {
    private final Clock clock;
    private final ReportService reportService;
    private final WeeklyReportCommentRepository commentRepository;
    private final AiClient aiClient;

    public WeeklyCommentResponse getComment(Long userId, LocalDate weekStart) {
        WeeklyReportResponse report = reportService.getWeekly(userId, weekStart);
        LocalDate start = report.weekStart();

        if (WeeklyCommentPrompt.hasNoData(report.summary()))
            return WeeklyCommentResponse.noData(start);
        if (!aiClient.isEnabled())
            return WeeklyCommentResponse.unavailable(start);

        String userMessage = WeeklyCommentPrompt.userMessage(report);
        String inputHash = WeeklyCommentPrompt.hash(aiClient.model(), userMessage);

        // 같은 주·같은 기록이면 저장된 코멘트 재사용
        Optional<WeeklyReportComment> cached = commentRepository.findByUserIdAndWeekStart(userId, start);
        if (cached.isPresent() && cached.get().getInputHash().equals(inputHash))
            return WeeklyCommentResponse.ready(start, cached.get().getComment());

        // 실패·차단된 결과는 저장하지 않는다 → 다음 요청에서 다시 시도
        Optional<String> comment = aiClient.complete(WeeklyCommentPrompt.SYSTEM, userMessage)
                .map(WeeklyCommentPrompt::sanitize);
        if (comment.isEmpty())
            return WeeklyCommentResponse.unavailable(start);

        commentRepository.upsert(userId, start, inputHash, comment.get(), aiClient.model(), clock.instant());
        return WeeklyCommentResponse.ready(start, comment.get());
    }
}
