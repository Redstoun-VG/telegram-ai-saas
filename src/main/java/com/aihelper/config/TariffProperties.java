package com.aihelper.config;

import com.aihelper.entity.SubscriptionPlan;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "tariff")
public class TariffProperties {

    private Map<SubscriptionPlan, PlanLimits> plans = new HashMap<>();

    @Data
    public static class PlanLimits {
        private int messagesPerDay;
        private int maxTokens;
        private int contextMessages;
    }
}