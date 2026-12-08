package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.NotificationDelivery;
import com.EnglishApp.notification_service.domain.model.NotificationDeliveryId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationDeliveryRepository
        extends JpaRepository<NotificationDelivery, NotificationDeliveryId>, NotificationDeliveryRepoCustom {
}
