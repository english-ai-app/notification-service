package com.EnglishApp.notification_service.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;
import java.util.List;

public record NotificationTypePreferenceRequest(
        @NotBlank String code,
        @NotNull Boolean enabled,
        @NotNull @Size(max = 24) List<@NotNull LocalTime> reminderTimes
) {
}
