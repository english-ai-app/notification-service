package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.UserNotificationSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserNotificationSettingRepository extends JpaRepository<UserNotificationSetting, Long> {
    @Query(value = "SELECT * FROM user_notification_settings WHERE user_id = :userId FOR UPDATE", nativeQuery = true)
    Optional<UserNotificationSetting> findByUserIdForUpdate(@Param("userId") Long userId);
}
