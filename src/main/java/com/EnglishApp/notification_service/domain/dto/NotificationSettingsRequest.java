package com.EnglishApp.notification_service.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record NotificationSettingsRequest(
        @NotNull @Positive Long userId,
        @NotNull Boolean pushEnabled,
        @NotBlank String timezone,
        @NotEmpty List<@Valid NotificationTypePreferenceRequest> notificationTypes
) {
}
