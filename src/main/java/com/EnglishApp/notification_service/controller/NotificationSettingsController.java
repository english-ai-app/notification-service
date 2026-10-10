package com.EnglishApp.notification_service.controller;

import com.EnglishApp.notification_service.domain.dto.NotificationSettingsRequest;
import com.EnglishApp.notification_service.domain.dto.NotificationSettingsResponse;
import com.EnglishApp.notification_service.service.NotificationSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications/settings")
public class NotificationSettingsController {
    private final NotificationSettingsService settingsService;

    @GetMapping
    public NotificationSettingsResponse getSettings(@AuthenticationPrincipal Jwt jwt) {
        return settingsService.getSettings(getUserId(jwt));
    }

    @PutMapping
    public NotificationSettingsResponse updateSettings(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody NotificationSettingsRequest request
    ) {
        return settingsService.updateSettings(getUserId(jwt), request);
    }

    private long getUserId(Jwt jwt) {
        Object userIdClaim = jwt.getClaim("userId");
        if (!(userIdClaim instanceof Number userId) || userId.longValue() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authenticated token has no valid user id"
            );
        }
        return userId.longValue();
    }
}
