package com.EnglishApp.notification_service.service;

import com.EnglishApp.notification_service.domain.dto.TestNotificationRequest;
import com.EnglishApp.notification_service.domain.dto.TestNotificationResponse;
import com.EnglishApp.notification_service.domain.dto.PushNotificationRequest;

public interface FirebasePushService {
    TestNotificationResponse sendTest(Long userId, TestNotificationRequest request);

    TestNotificationResponse send(Long userId, PushNotificationRequest request);
}
