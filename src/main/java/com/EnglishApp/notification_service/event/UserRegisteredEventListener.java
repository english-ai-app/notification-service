package com.EnglishApp.notification_service.event;

import com.EnglishApp.notification_service.service.NotificationSettingsService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserRegisteredEventListener {
    private final ObjectMapper objectMapper;
    private final NotificationSettingsService settingsService;

    @KafkaListener(
            topics = "${app.kafka.user-registered-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onUserRegistered(String payload) {
        try {
            UserRegisteredEvent event = objectMapper.readValue(payload, UserRegisteredEvent.class);
            if (event.userId() == null || event.userId() <= 0) {
                throw new IllegalArgumentException("User registered event has an invalid userId");
            }
            settingsService.initializeUserSettings(event.userId());
            log.info("user_notification_settings_initialized userId={}", event.userId());
        } catch (JsonProcessingException exception) {
            log.error("user_registered_event_deserialization_failed payload={}", payload, exception);
            throw new IllegalArgumentException("Invalid user registered event payload", exception);
        }
    }
}
