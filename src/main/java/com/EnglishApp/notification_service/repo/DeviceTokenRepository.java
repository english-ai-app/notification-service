package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.DeviceToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {
    List<DeviceToken> findByUserId(Long userId);

    List<DeviceToken> findByUserIdAndStatus(Long userId, int status);

    Optional<DeviceToken> findByToken(String token);

    @Transactional
    long deleteByToken(String token);

    @Transactional
    long deleteByUserIdAndToken(Long userId, String token);
}
