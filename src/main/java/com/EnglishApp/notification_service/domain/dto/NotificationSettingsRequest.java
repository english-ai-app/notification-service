package com.EnglishApp.notification_service.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record NotificationSettingsRequest(
        @NotNull Boolean pushEnabled,
        @NotBlank String timezone,
        @NotEmpty List<@Valid NotificationTypePreferenceRequest> notificationTypes
) {
}
