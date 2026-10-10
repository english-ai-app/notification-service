package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.UserNotificationSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserNotificationSettingRepository extends JpaRepository<UserNotificationSetting, Long> {
}
