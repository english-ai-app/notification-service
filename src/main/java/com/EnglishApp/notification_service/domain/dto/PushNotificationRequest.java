package com.EnglishApp.notification_service.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class PushNotificationRequest {
    private String notificationType;
    private String title;
    private String body;
    private Map<String, String> data;
}
