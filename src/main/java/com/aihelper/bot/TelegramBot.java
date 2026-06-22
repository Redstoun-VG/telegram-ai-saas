package com.aihelper.bot;

import com.aihelper.config.TariffProperties;
import com.aihelper.entity.User;
import com.aihelper.service.ChatMessageService;
import com.aihelper.service.MimoService;
import com.aihelper.service.TariffService;
import com.aihelper.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import java.time.format.DateTimeFormatter;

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
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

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

        if ("/adm".equals(text)) {
            handleAdm(update);
            return;
        }

        if ("/users".equals(text)) {
            handleUsers(update);
            return;
        }

        if ("/stats".equals(text)) {
            handleStats(update);
            return;
        }

        if ("/usage".equals(text)) {
            handleUsage(update);
            return;
        }

        if ("/clear".equals(text)) {
            handleClear(update);
            return;
        }

        if (text.startsWith("/setplan ")) {
            handleSetPlan(update);
            return;
        }

        if (text.startsWith("/user ")) {
            handleUserInfo(update);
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

    // ========================
    //      ADMIN PANEL
    // ========================

    private boolean isAdmin(Update update) {
        Long telegramId = update.getMessage().getFrom().getId();
        Optional<User> userOpt = userService.findByTelegramId(telegramId);
        return userOpt.isPresent() && userOpt.get().getRole() == com.aihelper.entity.Role.ADMIN;
    }

    private void handleAdm(Update update) {
        Long chatId = update.getMessage().getChatId();

        if (!isAdmin(update)) {
            sendMessage(chatId, "⛔ Нет доступа.");
            return;
        }

        sendMessage(chatId, "🛠 Панель администратора\n\n" +
                "/users — пользователи\n" +
                "/stats — статистика\n" +
                "/setplan <id> <FREE|PREMIUM|VIP> — сменить тариф\n" +
                "/user <id> — информация о пользователе");

    }

    private void handleUsers(Update update) {
        Long chatId = update.getMessage().getChatId();

        if (!isAdmin(update)) {
            sendMessage(chatId, "⛔ Нет доступа.");
            return;
        }

        long total = userService.countAllUsers();
        sendMessage(chatId, "👥 Всего пользователей: " + total);
    }

    private void handleStats(Update update) {
        Long chatId = update.getMessage().getChatId();

        if (!isAdmin(update)) {
            sendMessage(chatId, "⛔ Нет доступа.");
            return;
        }

        long totalUsers = userService.countAllUsers();
        long totalMessages = chatMessageService.countAll();
        long totalTokens = tariffService.getTotalTokensUsed();
        long freeUsers = userService.countBySubscriptionPlan(com.aihelper.entity.SubscriptionPlan.FREE);
        long premiumUsers = userService.countBySubscriptionPlan(com.aihelper.entity.SubscriptionPlan.PREMIUM);
        long vipUsers = userService.countBySubscriptionPlan(com.aihelper.entity.SubscriptionPlan.VIP);
        sendMessage(chatId, String.format(
                """
               📊 Статистика

               👥 Пользователей: %d

               💬 Сообщений: %d
               🔤 Токенов всего: %d

               🆓 FREE: %d
               ⭐ PREMIUM: %d
               💎 VIP: %d
               """,
                totalUsers, totalMessages, totalTokens,
                freeUsers, premiumUsers, vipUsers));
    }

    // ========================
    //    USER COMMANDS
    // ========================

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

    private void handleUsage(Update update) {
        Long chatId = update.getMessage().getChatId();
        Long telegramId = update.getMessage().getFrom().getId();
        Optional<User> userOpt = userService.findByTelegramId(telegramId);

        if (userOpt.isEmpty()) {
            sendMessage(chatId, "Пожалуйста, сначала нажмите /start");
            return;
        }

        User user = userOpt.get();
        TariffProperties.PlanLimits limits = tariffService.getPlanLimits(user);
        long messagesUsedToday = tariffService.getMessagesUsedToday(user);
        long tokensToday = tariffService.getTokensUsedToday(user);
        long tokensTotal = tariffService.getTokensUsedTotal(user);

        String usage = String.format("""
               📊 Использование

               📨 Сообщений сегодня: %d / %d

               🔤 Токенов сегодня: %d
               🔤 Токенов всего: %d

               🤖 Макс. токенов/запрос: %d
               💬 Контекст: %d сообщений
               """,
                messagesUsedToday, limits.getMessagesPerDay(),
                tokensToday,
                tokensTotal,
                limits.getMaxTokens(),
                limits.getContextMessages());

        sendMessage(chatId, usage);
    }

    private void handleUserInfo(Update update) {
        Long chatId = update.getMessage().getChatId();

        if (!isAdmin(update)) {
            sendMessage(chatId, "⛔ Нет доступа.");
            return;
        }

        String[] parts = update.getMessage().getText().split("\\s+");
        if (parts.length != 2) {
            sendMessage(chatId, "Формат: /user <telegramId>");
            return;
        }

        Long targetId;
        try {
            targetId = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            sendMessage(chatId, "⛔ Неверный ID.");
            return;
        }

        Optional<User> userOpt = userService.findByTelegramId(targetId);
        if (userOpt.isEmpty()) {
            sendMessage(chatId, "⛔ Пользователь не найден.");
            return;
        }

        User u = userOpt.get();
        sendMessage(chatId, String.format("""
               👤 Пользователь

               🆔 Telegram ID: %d
               👤 Имя: %s
               👤 Username: %s

               🛡 Роль: %s
               🎯 Тариф: %s

               📅 Зарегистрирован: %s
               🕒 Последняя активность: %s
               """,
                u.getTelegramId(),
                u.getFirstName() != null ? u.getFirstName() : "не задано",
                u.getUsername() != null ? "@" + u.getUsername() : "не задан",
                u.getRole(),
                u.getSubscriptionPlan(),
                u.getCreatedAt() != null ? u.getCreatedAt().format(DT_FMT) : "нет данных",
                u.getLastActiveAt() != null ? u.getLastActiveAt().format(DT_FMT) : "нет данных"));
    }

    private void handleClear(Update update) {
        Long chatId = update.getMessage().getChatId();
        Long telegramId = update.getMessage().getFrom().getId();
        Optional<User> userOpt = userService.findByTelegramId(telegramId);

        if (userOpt.isEmpty()) {
            sendMessage(chatId, "Пожалуйста, сначала нажмите /start");
            return;
        }

        User user = userOpt.get();
        chatMessageService.clearHistory(user);
        sendMessage(chatId, "🧹 История диалога очищена.\nКонтекст сброшен.");
    }



    private void handleSetPlan(Update update) {
        Long chatId = update.getMessage().getChatId();

        if (!isAdmin(update)) {
            sendMessage(chatId, "⛔ Нет доступа.");
            return;
        }


        String[] parts = update.getMessage().getText().split("\\s+");
        if (parts.length != 3) {
            sendMessage(chatId, "Формат: /setplan <telegramId> <FREE|PREMIUM|VIP>");
            return;
        }

        Long targetTelegramId;
        try {
            targetTelegramId = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            sendMessage(chatId, "⛔ Неверный ID.");
            return;
        }

        com.aihelper.entity.SubscriptionPlan plan;
        try {
            plan = com.aihelper.entity.SubscriptionPlan.valueOf(parts[2].toUpperCase());
        } catch (IllegalArgumentException e) {
            sendMessage(chatId, "⛔ Неверный тариф. Доступные: FREE, PREMIUM, VIP");
            return;
        }

        boolean updated = userService.setSubscriptionPlan(targetTelegramId, plan);
        if (updated) {
            sendMessage(chatId, "✅ Тариф пользователя " + targetTelegramId + " изменён на " + plan);
        } else {
            sendMessage(chatId, "⛔ Пользователь не найден.");
        }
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

    // ========================
    //     SEND HELPERS
    // ========================

    private void sendMessage(Long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);

        try {
            execute(message);
        } catch (TelegramApiException e) {
            log.error("Failed to send message to chat {}: {}", chatId, e.getMessage());
        }
    }
}
