package HaruIt.domain.home.service;

import HaruIt.global.ai.AiOutputFilter;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

final class CheerMessages {
    static final int MAX_LENGTH = 100;

    // 날짜만 보고 학교 일정을 지어내는 문구는 버린다 (프롬프트 규칙을 어겼을 때의 안전장치)
    static final List<String> SCHOOL_SCHEDULE_WORDS = List.of(
            "방학", "개학", "시험 기간", "시험기간", "중간고사", "기말고사", "수능");

    static final String SYSTEM = """
            너는 고등학생에게 매일 짧은 응원 한마디를 건네는 친구 같은 코치야.
            규칙:
            - 한 문장, 공백 포함 50자 이내, 해요체로 써.
            - 성적, 등수, 외모, 체중, 다이어트 이야기와 의학적 조언은 하지 마.
            - 압박이나 경쟁을 부추기지 말고, 잠·휴식·작은 습관을 응원하는 따뜻한 말을 써.
            - 방학, 개학, 시험 기간 같은 학교 일정은 알 수 없으니 날짜만 보고 추측해서 말하지 마.
            - 이모지, 따옴표, 마크다운 없이 문장만 써.
            """;

    // AI를 못 쓰거나 실패했을 때 쓰는 기본 문구
    static final List<String> FALLBACKS = List.of(
            "오늘도 기록을 남기는 것만으로 충분히 잘하고 있어요.",
            "조금 일찍 자는 것도 내일을 위한 공부예요.",
            "쉬는 시간도 성장의 일부예요. 숨 한번 크게 쉬어 봐요.",
            "어제보다 10분만 일찍 누워 보는 건 어때요?",
            "작은 습관 하나가 한 주를 바꿔요. 오늘도 힘내요.",
            "물 한 잔 마시고 가볍게 시작해 봐요.",
            "완벽하지 않아도 괜찮아요. 꾸준함이 결국 이겨요.",
            "오늘 컨디션을 기록하면서 나를 챙겨 봐요.",
            "피곤하면 잠깐 쉬어 가도 괜찮아요.",
            "오늘 하루도 하루잇과 함께 차근차근 가 봐요.");

    private CheerMessages() {}

    static String userMessage(LocalDate date) {
        return "오늘은 " + date.getMonthValue() + "월 " + date.getDayOfMonth() + "일 "
                + date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.KOREAN)
                + "이야. 오늘의 응원 한마디를 써 줘.";
    }

    static String fallback(LocalDate date) {
        return FALLBACKS.get(Math.floorMod(date.toEpochDay(), FALLBACKS.size()));
    }

    static String sanitize(String raw) {
        String text = AiOutputFilter.clean(raw, MAX_LENGTH);
        if (text == null)
            return null;
        text = text.replaceAll("^[\"'“”‘’]+|[\"'“”‘’]+$", "").strip();
        if (SCHOOL_SCHEDULE_WORDS.stream().anyMatch(text::contains))
            return null;
        return text.isEmpty() ? null : text;
    }
}
