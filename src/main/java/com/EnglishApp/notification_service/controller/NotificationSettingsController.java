package com.EnglishApp.notification_service.controller;

import com.EnglishApp.notification_service.domain.dto.NotificationSettingsRequest;
import com.EnglishApp.notification_service.domain.dto.NotificationSettingsResponse;
import com.EnglishApp.notification_service.service.NotificationSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalTime;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications/settings")
public class NotificationSettingsController {
    private final NotificationSettingsService settingsService;

    @GetMapping
    public NotificationSettingsResponse getSettings(@RequestParam long userId) {
        return settingsService.getSettings(userId);
    }

    @PutMapping
    public NotificationSettingsResponse updateSettings(@Valid @RequestBody NotificationSettingsRequest request) {
        return settingsService.updateSettings(request.userId(), request);
    }

    @DeleteMapping("/{typeCode}/schedules")
    public NotificationSettingsResponse deleteReminderTime(
            @PathVariable String typeCode,
            @RequestParam long userId,
            @RequestParam LocalTime time
    ) {
        return settingsService.deleteReminderTime(userId, typeCode, time);
    }
}
