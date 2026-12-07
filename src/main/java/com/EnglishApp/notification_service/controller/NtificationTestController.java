package com.EnglishApp.notification_service.controller;

import com.EnglishApp.notification_service.domain.dto.NotificationJobResponse;
import com.EnglishApp.notification_service.domain.dto.TestNotificationRequest;
import com.EnglishApp.notification_service.domain.dto.TestNotificationResponse;
import com.EnglishApp.notification_service.service.AuthenticatedUserService;
import com.EnglishApp.notification_service.service.FirebasePushService;
import com.EnglishApp.notification_service.service.StreakReminderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications")
public class NtificationTestController {
    private final StreakReminderService streakReminderService;
    private final FirebasePushService firebasePushService;
    private final AuthenticatedUserService authenticatedUserService;

    @PostMapping("/jobs/streak/test")
    public NotificationJobResponse testStreakReminderJob() {
        return streakReminderService.sendDueReminders();
    }

    @PostMapping("/test")
    public TestNotificationResponse sendTestNotification(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TestNotificationRequest request
    ) {
        return firebasePushService.sendTest(authenticatedUserService.getUserId(jwt), request);
    }
}
