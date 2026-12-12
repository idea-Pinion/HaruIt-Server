package HaruIt.global.ai;

import java.util.Optional;

public interface AiClient {
    boolean isEnabled();

    String model();

    Optional<String> complete(String systemPrompt, String userPrompt);
}
