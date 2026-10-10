package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.model.NotificationPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationPreferenceRepository extends JpaRepository<NotificationPreference, Long> {
    List<NotificationPreference> findByUserId(Long userId);

    List<NotificationPreference> findByUserIdAndChannel(Long userId, String channel);

    Optional<NotificationPreference> findByUserIdAndChannelAndCategory(
            Long userId,
            String channel,
            String category
    );
}
