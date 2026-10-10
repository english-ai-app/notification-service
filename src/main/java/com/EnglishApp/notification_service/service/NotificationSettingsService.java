package com.EnglishApp.notification_service.service;

import com.EnglishApp.notification_service.domain.dto.NotificationSettingsRequest;
import com.EnglishApp.notification_service.domain.dto.NotificationSettingsResponse;
import com.EnglishApp.notification_service.domain.model.NotificationPreference;
import com.EnglishApp.notification_service.repo.NotificationPreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class NotificationSettingsService {
    private static final String PUSH_CHANNEL = "PUSH";
    private static final Map<String, Boolean> DEFAULT_ENABLED = Map.of(
            "ALL", true,
            "REVIEW_REMINDER", true,
            "STREAK", true,
            "QUEST", true,
            "ACHIEVEMENT", true,
            "GROUP", true,
            "SOCIAL", true,
            "SYSTEM", true
    );

    private final NotificationPreferenceRepository preferenceRepository;

    @Transactional(readOnly = true)
    public NotificationSettingsResponse getSettings(long userId) {
        Map<String, NotificationPreference> preferences = findPreferences(userId);
        NotificationSettingsResponse defaults = NotificationSettingsResponse.defaults();
        return new NotificationSettingsResponse(
                enabled(preferences, "ALL"),
                enabled(preferences, "REVIEW_REMINDER"),
                scheduledTime(preferences, "REVIEW_REMINDER", defaults.reviewReminderTime()),
                enabled(preferences, "STREAK"),
                scheduledTime(preferences, "STREAK", defaults.streakReminderTime()),
                enabled(preferences, "QUEST"),
                enabled(preferences, "ACHIEVEMENT"),
                enabled(preferences, "GROUP"),
                enabled(preferences, "SOCIAL"),
                enabled(preferences, "SYSTEM")
        );
    }

    @Transactional
    public NotificationSettingsResponse updateSettings(
            long userId,
            NotificationSettingsRequest request
    ) {
        save(userId, "ALL", request.enabled(), null);
        save(userId, "REVIEW_REMINDER", request.reviewReminderEnabled(), request.reviewReminderTime());
        save(userId, "STREAK", request.streakReminderEnabled(), request.streakReminderTime());
        save(userId, "QUEST", request.questEnabled(), null);
        save(userId, "ACHIEVEMENT", request.achievementEnabled(), null);
        save(userId, "GROUP", request.groupActivityEnabled(), null);
        save(userId, "SOCIAL", request.socialEnabled(), null);
        save(userId, "SYSTEM", request.systemEnabled(), null);
        return getSettings(userId);
    }

    private Map<String, NotificationPreference> findPreferences(long userId) {
        Map<String, NotificationPreference> preferences = new HashMap<>();
        preferenceRepository.findByUserIdAndChannel(userId, PUSH_CHANNEL)
                .forEach(preference -> preferences.put(preference.getCategory(), preference));
        return preferences;
    }

    private boolean enabled(Map<String, NotificationPreference> preferences, String category) {
        NotificationPreference preference = preferences.get(category);
        return preference == null
                ? DEFAULT_ENABLED.get(category)
                : Boolean.TRUE.equals(preference.getEnabled());
    }

    private LocalTime scheduledTime(
            Map<String, NotificationPreference> preferences,
            String category,
            LocalTime defaultValue
    ) {
        NotificationPreference preference = preferences.get(category);
        return preference == null || preference.getScheduledTime() == null
                ? defaultValue
                : preference.getScheduledTime();
    }

    private void save(long userId, String category, boolean enabled, LocalTime scheduledTime) {
        NotificationPreference preference = preferenceRepository
                .findByUserIdAndChannelAndCategory(userId, PUSH_CHANNEL, category)
                .orElseGet(() -> NotificationPreference.builder()
                        .userId(userId)
                        .channel(PUSH_CHANNEL)
                        .category(category)
                        .build());
        preference.setEnabled(enabled);
        preference.setScheduledTime(scheduledTime);
        preferenceRepository.save(preference);
    }
}
