package com.aihelper.repository;

import com.aihelper.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import com.aihelper.entity.SubscriptionPlan;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByTelegramId(Long telegramId);

    boolean existsByTelegramId(Long telegramId);

    long countBySubscriptionPlan(SubscriptionPlan plan);
}
