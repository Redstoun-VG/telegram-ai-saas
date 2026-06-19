package com.aihelper.service;

import com.aihelper.entity.TokenUsage;
import com.aihelper.entity.User;
import com.aihelper.repository.TokenUsageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenUsageService {

    private final TokenUsageRepository tokenUsageRepository;

    @Transactional
    public void saveUsage(User user, Map<String, Object> usage, String model) {
        try {
            if (usage == null) {
                log.warn("Usage is null, skipping token stats save for user {}", user.getTelegramId());
                return;
            }

            int promptTokens     = safeInt(usage.get("prompt_tokens"));
            int completionTokens = safeInt(usage.get("completion_tokens"));
            int totalTokens      = safeInt(usage.get("total_tokens"));

            TokenUsage tokenUsage = TokenUsage.builder()
                    .user(user)
                    .promptTokens(promptTokens)
                    .completionTokens(completionTokens)
                    .totalTokens(totalTokens)
                    .model(model)
                    .build();

            tokenUsageRepository.save(tokenUsage);

            log.debug("Token usage saved: user={}, prompt={}, completion={}, total={}, model={}",
                    user.getTelegramId(), promptTokens, completionTokens, totalTokens, model);

        } catch (Exception e) {
            log.error("Failed to save token usage for user {}: {}", user.getTelegramId(), e.getMessage(), e);
        }
    }

    public List<TokenUsage> getByUser(User user) {
        return tokenUsageRepository.findByUserOrderByCreatedAtDesc(user);
    }

    private int safeInt(Object value) {
        if (value == null) {
            log.warn("Token usage field is null, defaulting to 0");
            return 0;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        log.warn("Token usage field has unexpected type {}: {}, defaulting to 0",
                value.getClass().getSimpleName(), value);
        return 0;
    }
}