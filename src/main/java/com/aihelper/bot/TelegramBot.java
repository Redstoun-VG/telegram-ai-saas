package com.aihelper.bot;

import com.aihelper.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import com.aihelper.service.MimoService;

@Slf4j
@Component
public class TelegramBot extends TelegramLongPollingBot {

    private final String botName;
    private final UserService userService;
    private final MimoService mimoService;

    public TelegramBot(@Value("${telegram.bot.token}") String botToken,
                       @Value("${telegram.bot.username}") String botName,
                       UserService userService,
                       MimoService mimoService) {
        super(botToken);
        this.botName = botName;
        this.userService = userService;
        this.mimoService = mimoService;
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

        try {

            sendMessage(chatId, "⏳ Думаю...");

            String response = mimoService.ask(text);

            sendMessage(chatId, response);

        } catch (Exception e) {

            log.error("Error processing message", e);

            sendMessage(
                    chatId,
                    "Произошла ошибка при обращении к AI."
            );
        }
    }

    private void handleStart(Update update) {
        Long chatId = update.getMessage().getChatId();
        User telegramUser = update.getMessage().getFrom();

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
