package com.aihelper.bot;

import com.aihelper.config.TariffProperties;
import com.aihelper.service.ChatMessageService;
import com.aihelper.service.MimoService;
import com.aihelper.service.TariffService;
import com.aihelper.service.UserService;
import com.aihelper.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class TelegramBot extends TelegramLongPollingBot {

    private final String botName;
    private final UserService userService;
    private final MimoService mimoService;
    private final ChatMessageService chatMessageService;
    private final TariffService tariffService;

    public TelegramBot(@Value("${telegram.bot.token}") String botToken,
                       @Value("${telegram.bot.username}") String botName,
                       UserService userService,
                       MimoService mimoService,
                       ChatMessageService chatMessageService,
                       TariffService tariffService) {
        super(botToken);
        this.botName = botName;
        this.userService = userService;
        this.mimoService = mimoService;
        this.chatMessageService = chatMessageService;
        this.tariffService = tariffService;
    }

    @Override
    public String getBotUsername() {
        return botName;
    }

    @Override
    public void onUpdateReceived(Update update) {

        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        String text = update.getMessage().getText();
        Long chatId = update.getMessage().getChatId();

        if ("/start".equals(text)) {
            handleStart(update);
            return;
        }

        if ("/profile".equals(text)) {
                        handleProfile(update);
                        return;
                    }

        Long telegramId = update.getMessage().getFrom().getId();
        Optional<User> userOpt = userService.findByTelegramId(telegramId);

        if (userOpt.isEmpty()) {
            sendMessage(chatId, "Пожалуйста, сначала нажмите /start");
            return;
        }

        User user = userOpt.get();

        if (!tariffService.canSendMessage(user)) {
            sendMessage(chatId,
                    "⚠️ Дневной лимит сообщений исчерпан.\n" +
                            "Тариф: " + user.getSubscriptionPlan() + "\n" +
                            "Лимит обновится завтра.");
            return;
        }



        try {
            chatMessageService.saveUserMessage(user, text);

            int contextSize = tariffService.getContextSize(user);
            List<Map<String, String>> context = chatMessageService.buildContext(user, contextSize);

            String response = mimoService.ask(user, context);

            chatMessageService.saveAssistantMessage(user, response);

            sendMessage(chatId, response);

        } catch (Exception e) {
            log.error("Error processing message for telegramId={}", telegramId, e);
            sendMessage(chatId, "Произошла ошибка при обращении к AI.");
        }
    }

        private void handleProfile(Update update) {
                Long chatId = update.getMessage().getChatId();
                Long telegramId = update.getMessage().getFrom().getId();
                Optional<User> userOpt = userService.findByTelegramId(telegramId);

                        if (userOpt.isEmpty()) {
                        sendMessage(chatId, "Пожалуйста, сначала нажмите /start");
                        return;
                    }

                        User user = userOpt.get();
                TariffProperties.PlanLimits limits = tariffService.getPlanLimits(user);
                long used = tariffService.getMessagesUsedToday(user);
                int remaining = tariffService.getMessagesRemaining(user);

                        String profile = String.format("""
                👤 Ваш профиль

                Тариф: %s

                📨 Сообщения сегодня: %d / %d
                📊 Осталось: %d

                🤖 max_tokens: %d
                💬 Контекст: %d сообщений
                """,
                                user.getSubscriptionPlan(),
                                used, limits.getMessagesPerDay(),
                                remaining,
                                limits.getMaxTokens(),
                                limits.getContextMessages());

                        sendMessage(chatId, profile);
            }



    private void handleStart(Update update) {
        Long chatId = update.getMessage().getChatId();
        org.telegram.telegrambots.meta.api.objects.User telegramUser = update.getMessage().getFrom();

        userService.registerUser(
                telegramUser.getId(),
                telegramUser.getUserName(),
                telegramUser.getFirstName()
        );

        sendMessage(chatId, "Привет, " + telegramUser.getFirstName() + "!\nЯ AI Helper Bot.");
    }

    private void sendMessage(Long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText(text);

        try {
            execute(message);
        } catch (TelegramApiException e) {
            log.error("Failed to send message to chat {}: {}", chatId, e.getMessage());
        }
    }
}