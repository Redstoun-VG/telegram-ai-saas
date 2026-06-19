package com.aihelper.repository;

import com.aihelper.entity.ChatMessage;
import com.aihelper.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findTop10ByUserOrderByCreatedAtDesc(User user);
}