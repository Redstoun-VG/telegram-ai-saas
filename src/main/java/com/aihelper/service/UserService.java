package com.aihelper.service;

import com.aihelper.entity.Role;
import com.aihelper.entity.SubscriptionPlan;
import com.aihelper.entity.User;
import com.aihelper.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public User registerUser(Long telegramId, String username, String firstName) {
        Optional<User> existing = userRepository.findByTelegramId(telegramId);

        if (existing.isPresent()) {
            User user = existing.get();
            user.setUsername(username);
            user.setFirstName(firstName);
            user.setLastActiveAt(LocalDateTime.now());
            log.debug("User updated: telegramId={}", telegramId);
            return userRepository.save(user);
        }

        User user = User.builder()
                .telegramId(telegramId)
                .username(username)
                .firstName(firstName)
                .role(Role.USER)
                .subscriptionPlan(SubscriptionPlan.FREE)
                .lastActiveAt(LocalDateTime.now())
                .build();

        log.debug("User registered: telegramId={}", telegramId);
        return userRepository.save(user);
    }

    public Optional<User> findByTelegramId(Long telegramId) {
        return userRepository.findByTelegramId(telegramId);
    }

    public boolean existsByTelegramId(Long telegramId) {
        return userRepository.existsByTelegramId(telegramId);
    }

    @Transactional
    public void updateLastActive(Long telegramId) {
        userRepository.findByTelegramId(telegramId).ifPresent(user -> {
            user.setLastActiveAt(LocalDateTime.now());
            userRepository.save(user);
        });
    }

    public long countAllUsers() {
        return userRepository.count();
    }

    public long countBySubscriptionPlan(SubscriptionPlan plan) {
        return userRepository.countBySubscriptionPlan(plan);
    }

    @Transactional
    public boolean setSubscriptionPlan(Long telegramId, SubscriptionPlan plan) {
        Optional<User> userOpt = userRepository.findByTelegramId(telegramId);
        if (userOpt.isEmpty()) {
            return false;
        }
        User user = userOpt.get();
        user.setSubscriptionPlan(plan);
        userRepository.save(user);
        log.info("User {} plan changed to {}", telegramId, plan);
        return true;
    }
}
