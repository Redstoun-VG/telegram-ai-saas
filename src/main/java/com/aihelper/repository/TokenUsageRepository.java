package com.aihelper.repository;

import com.aihelper.entity.TokenUsage;
import com.aihelper.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface TokenUsageRepository extends JpaRepository<TokenUsage, Long> {

    List<TokenUsage> findByUserOrderByCreatedAtDesc(User user);
        long countByUserAndCreatedAtAfter(User user, LocalDateTime after);
}