package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.NotificationOptionSet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationTemplateRepository
        extends JpaRepository<NotificationOptionSet, Long>, NotificationTemplateRepoCustom {
}
