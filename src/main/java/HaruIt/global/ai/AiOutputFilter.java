package HaruIt.global.ai;

import java.util.List;

public final class AiOutputFilter {
    private static final List<String> BLOCKED_WORDS = List.of(
            "진단", "처방", "질환", "장애", "우울", "불면증", "수면제", "약물", "다이어트");

    private AiOutputFilter() {}

    public static String clean(String raw, int maxLength) {
        if (raw == null)
            return null;
        String text = raw.replace("*", "").replace("#", "").replaceAll("\\s+", " ").strip();
        if (text.isEmpty() || BLOCKED_WORDS.stream().anyMatch(text::contains))
            return null;
        return text.length() > maxLength ? text.substring(0, maxLength) : text;
    }
}
