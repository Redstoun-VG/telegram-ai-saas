package com.aihelper.service;

import com.aihelper.config.AiProperties;
import com.aihelper.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class MimoService {

    private final RestClient restClient;
    private final AiProperties aiProperties;
    private final TokenUsageService tokenUsageService;
    private final TariffService tariffService;

    @SuppressWarnings("unchecked")
    public String ask(User user, List<Map<String, String>> messages) {
        long start = System.currentTimeMillis();

        Map<String, Object> request = Map.of(
                "model", aiProperties.getModel(),
                "max_tokens", tariffService.getMaxTokens(user),
                "messages", messages
        );

        try {
            Map<String, Object> response = restClient.post()
                    .uri(aiProperties.getUrl())
                    .header("Authorization", "Bearer " + aiProperties.getKey())
                    .header("Content-Type", "application/json")
                    .body(request)
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                log.error("MiMo API returned null response");
                return "Ошибка: пустой ответ от AI.";
            }

            List<Map<String, Object>> choices =
                    (List<Map<String, Object>>) response.get("choices");

            if (choices == null || choices.isEmpty()) {
                log.error("MiMo API returned empty choices. Response: {}", response);
                return "Ошибка: AI не вернул ответ.";
            }

            Map<String, Object> firstChoice = choices.get(0);
            Map<String, Object> message =
                    (Map<String, Object>) firstChoice.get("message");

            if (message == null) {
                log.error("MiMo API returned null message. Choice: {}", firstChoice);
                return "Ошибка: повреждённый ответ от AI.";
            }

            // Сохранить статистику токенов
            Map<String, Object> usage = (Map<String, Object>) response.get("usage");
                tokenUsageService.saveUsage(user, usage, aiProperties.getModel());

            String content = (String) message.get("content");
            log.info("AI response time: {} ms, tokens: {}",
                    System.currentTimeMillis() - start,
                    usage);

            if (content == null || content.isBlank()) {
                log.warn("MiMo API returned empty content");
                return "AI вернул пустой ответ.";
            }

            return content;

        } catch (Exception e) {
            log.error("Mimo API error", e);
            return "Ошибка при обращении к AI.";
        }
    }
}