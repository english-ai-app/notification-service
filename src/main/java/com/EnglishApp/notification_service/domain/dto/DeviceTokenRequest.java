package com.EnglishApp.notification_service.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DeviceTokenRequest(
        @NotBlank
        @Size(max = 512)
        String token,
        @NotBlank
        @Pattern(regexp = "(?i)ANDROID|IOS|WEB")
        String platform
) {
}
