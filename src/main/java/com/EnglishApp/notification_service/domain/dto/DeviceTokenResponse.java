package com.EnglishApp.notification_service.domain.dto;

public record DeviceTokenResponse(
        Long id,
        String platform,
        Boolean active
) {
}
