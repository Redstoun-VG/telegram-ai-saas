package com.aihelper.service;

import com.aihelper.config.TariffProperties;
import com.aihelper.entity.SubscriptionPlan;
import com.aihelper.entity.User;
import com.aihelper.repository.TokenUsageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class TariffService {

    private final TariffProperties tariffProperties;
    private final TokenUsageRepository tokenUsageRepository;

    public boolean canSendMessage(User user) {
        int remaining = getMessagesRemaining(user);
        log.debug("User {} ({}) — remaining messages today: {}",
                user.getTelegramId(), user.getSubscriptionPlan(), remaining);
        return remaining > 0;
    }

    public int getMessagesRemaining(User user) {
        TariffProperties.PlanLimits limits = getPlanLimits(user);
        long used = countToday(user);
        return (int) Math.max(0, limits.getMessagesPerDay() - used);
    }

    public int getMaxTokens(User user) {
        return getPlanLimits(user).getMaxTokens();
    }

    public int getContextSize(User user) {
        return getPlanLimits(user).getContextMessages();
    }

    public TariffProperties.PlanLimits getPlanLimits(User user) {
        SubscriptionPlan plan = user.getSubscriptionPlan();
        TariffProperties.PlanLimits limits = tariffProperties.getPlans().get(plan);
        if (limits == null) {
            log.warn("No tariff config for plan {}, falling back to FREE", plan);
            limits = tariffProperties.getPlans().get(SubscriptionPlan.FREE);
        }
        return limits;
    }

    public long getMessagesUsedToday(User user) {
                return countToday(user);
            }

    private long countToday(User user) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        return tokenUsageRepository.countByUserAndCreatedAtAfter(user, startOfDay);
    }

    public long getTokensUsedToday(User user) {
                LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
                return tokenUsageRepository.sumTotalTokensByUserAndCreatedAtAfter(user, startOfDay);
            }

            public long getTokensUsedTotal(User user) {
                return tokenUsageRepository.sumTotalTokensByUser(user);
            }

    public long getTotalTokensUsed() {
        return tokenUsageRepository.sumTotalTokens();
    }
}