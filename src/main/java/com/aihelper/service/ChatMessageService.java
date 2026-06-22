package com.aihelper.service;

import com.aihelper.entity.ChatMessage;
import com.aihelper.entity.MessageRole;
import com.aihelper.entity.User;
import com.aihelper.repository.ChatMessageRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatMessageService {

    private static final String SYSTEM_PROMPT = """
            Ты — AI Helper Bot. Отвечай кратко и по делу. \
            Общайся на русском языке, если пользователь пишет на русском. \
            Если пользователь пишет на английском — отвечай на английском.
            """;

    private final ChatMessageRepository chatMessageRepository;

    @Transactional
    public void saveUserMessage(User user, String content) {
        ChatMessage message = ChatMessage.builder()
                .user(user)
                .role(MessageRole.USER)
                .content(content)
                .build();
        chatMessageRepository.save(message);
        log.debug("Saved USER message for telegramId={}", user.getTelegramId());
    }

    @Transactional
    public void saveAssistantMessage(User user, String content) {
        ChatMessage message = ChatMessage.builder()
                .user(user)
                .role(MessageRole.ASSISTANT)
                .content(content)
                .build();
        chatMessageRepository.save(message);
        log.debug("Saved ASSISTANT message for telegramId={}", user.getTelegramId());
    }

    @Transactional(readOnly = true)
    public List<Map<String, String>> buildContext(User user, int contextSize) {
                List<ChatMessage> recent = chatMessageRepository.findByUserOrderByCreatedAtDesc(
                user, Pageable.ofSize(contextSize));
        Collections.reverse(recent);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));

        for (ChatMessage msg : recent) {
            messages.add(Map.of(
                    "role", msg.getRole().name().toLowerCase(),
                    "content", msg.getContent()
            ));
        }

        log.debug("Built context: {} messages for telegramId={}",
                messages.size(), user.getTelegramId());
        return messages;
    }

    @Transactional
    public void clearHistory(User user) {
        chatMessageRepository.deleteByUser(user);
        log.debug("Chat history cleared for user {}", user.getTelegramId());
    }

    public long countAll() {
        return chatMessageRepository.count();
    }
}