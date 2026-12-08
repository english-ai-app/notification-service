package com.EnglishApp.notification_service.repo;

import java.util.Optional;

public interface NotificationTemplateRepoCustom {
    Optional<String> findTemplate(String notificationType, String timeCode);
}
