package com.aihelper.repository;

import com.aihelper.entity.TokenUsage;
import com.aihelper.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TokenUsageRepository extends JpaRepository<TokenUsage, Long> {

    List<TokenUsage> findByUserOrderByCreatedAtDesc(User user);
        long countByUserAndCreatedAtAfter(User user, LocalDateTime after);

    @Query("SELECT COALESCE(SUM(t.totalTokens), 0) FROM TokenUsage t WHERE t.user = :user AND t.createdAt > :after")
    long sumTotalTokensByUserAndCreatedAtAfter(@Param("user") User user, @Param("after") LocalDateTime after);

            @Query("SELECT COALESCE(SUM(t.totalTokens), 0) FROM TokenUsage t WHERE t.user = :user")
    long sumTotalTokensByUser(@Param("user") User user);

    @Query("SELECT COALESCE(SUM(t.totalTokens), 0) FROM TokenUsage t")
    long sumTotalTokens();
}