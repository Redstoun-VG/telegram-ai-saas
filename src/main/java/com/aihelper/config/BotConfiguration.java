package com.aihelper.config;

import com.aihelper.bot.TelegramBot;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import jakarta.annotation.PostConstruct;

@Slf4j
@Configuration
public class BotConfiguration {

    private final TelegramBot telegramBot;

    public BotConfiguration(TelegramBot telegramBot) {
        this.telegramBot = telegramBot;
    }

    @PostConstruct
    public void init() {
        try {
            TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
            botsApi.registerBot(telegramBot);
            log.info("TelegramBot registered successfully");
        } catch (TelegramApiException e) {
            log.error("Failed to register TelegramBot: {}", e.getMessage(), e);
        }
    }
}
