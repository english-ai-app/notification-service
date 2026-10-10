package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.UserNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserNotificationRepository extends JpaRepository<UserNotification, Long> {
    List<UserNotification> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<UserNotification> findByUserIdAndReadOrderByCreatedAtDesc(Long userId, Boolean read);

    long countByUserIdAndReadFalse(Long userId);
}
