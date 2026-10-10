package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationTypeRepository extends JpaRepository<NotificationType, Long> {
    Optional<NotificationType> findByCode(String code);

    List<NotificationType> findByStatusOrderByGroupCodeAscNameAsc(int status);

    List<NotificationType> findByGroupCodeAndStatusOrderByNameAsc(String groupCode, Byte status);
}
