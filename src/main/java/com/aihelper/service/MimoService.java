package com.aihelper.service;

import com.aihelper.config.AiProperties;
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

    @SuppressWarnings("unchecked")
    public String ask(String prompt) {

        log.info("Mimo URL: {}", aiProperties.getUrl());
        log.info("Mimo Model: {}", aiProperties.getModel());
        log.info("API Key exists: {}", aiProperties.getKey() != null);
        log.info("API Key length: {}", aiProperties.getKey() == null ? 0 : aiProperties.getKey().length());

        Map<String, Object> request = Map.of(
                "model", aiProperties.getModel(),
                "messages", List.of(
                        Map.of(
                                "role", "user",
                                "content", prompt
                        )
                )
        );

        try {
            Map<String, Object> response = restClient.post()
                    .uri(aiProperties.getUrl())
                    .header("Authorization", "Bearer " + aiProperties.getKey())
                    .header("Content-Type", "application/json")
                    .body(request)
                    .retrieve()
                    .body(Map.class);

            List<Map<String, Object>> choices =
                    (List<Map<String, Object>>) response.get("choices");

            Map<String, Object> firstChoice = choices.get(0);

            Map<String, Object> message =
                    (Map<String, Object>) firstChoice.get("message");

            return (String) message.get("content");

        } catch (Exception e) {
            log.error("Mimo API error", e);
            return "Ошибка при обращении к AI.";
        }
    }
}