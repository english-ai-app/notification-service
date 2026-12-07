package com.EnglishApp.notification_service.service.impl;

import com.EnglishApp.notification_service.common.DataUtil;
import com.EnglishApp.notification_service.common.Const;
import com.EnglishApp.notification_service.domain.dto.PushNotificationRequest;
import com.EnglishApp.notification_service.domain.dto.TestNotificationRequest;
import com.EnglishApp.notification_service.domain.dto.TestNotificationResponse;
import com.EnglishApp.notification_service.domain.model.DeviceToken;
import com.EnglishApp.notification_service.domain.model.UserNotification;
import com.EnglishApp.notification_service.repo.DeviceTokenRepository;
import com.EnglishApp.notification_service.repo.UserNotificationRepository;
import com.EnglishApp.notification_service.service.FirebasePushService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.MulticastMessage;
import com.google.firebase.messaging.Notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service("firebasePushService")
@RequiredArgsConstructor
@Slf4j
public class FirebasePushServiceImpl implements FirebasePushService {
    private final ObjectProvider<FirebaseApp> firebaseAppProvider;
    private final DeviceTokenRepository deviceTokenRepository;
    private final UserNotificationRepository userNotificationRepository;
    private final ObjectMapper objectMapper;

    @Override
    public TestNotificationResponse sendTest(Long userId, TestNotificationRequest request) {
        return send(userId, PushNotificationRequest.builder()
                .notificationType(Const.SYSTEM)
                .title(request.title())
                .body(request.body())
                .data(request.data())
                .build());
    }

    @Override
    public TestNotificationResponse send(Long userId, PushNotificationRequest request) {
        List<DeviceToken> deviceTokens = deviceTokenRepository.findByUserIdAndStatus(userId, Const.ACTIVE_STATUS);
        if (deviceTokens.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No active FCM device tokens are registered for this user");
        }

        FirebaseApp firebaseApp = firebaseAppProvider.getIfAvailable();
        if (firebaseApp == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Firebase Admin credentials are not configured");
        }

        List<String> tokens = deviceTokens.stream().map(DeviceToken::getToken).toList();
        List<String> invalidTokens = new ArrayList<>();
        int sentCount = 0;
        int failedCount = 0;
        for (int start = 0; start < tokens.size(); start += Const.FCM_BATCH_SIZE) {
            List<String> tokenBatch = tokens.subList(start, Math.min(start + Const.FCM_BATCH_SIZE, tokens.size()));
            MulticastMessage message =
                    MulticastMessage.builder()
                            .addAllTokens(tokenBatch)
                            .setNotification(
                                    Notification.builder()
                                            .setTitle(request.getTitle())
                                            .setBody(request.getBody())
                                            .build())
                            .putAllData(request.getData() == null ? Map.of() : request.getData())
                            .build();

            BatchResponse batchResponse;
            try {
                batchResponse = FirebaseMessaging.getInstance(firebaseApp).sendEachForMulticast(message);
            } catch (FirebaseMessagingException exception) {
                log.error("FCM multicast request failed for userId={}", userId, exception);
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Firebase could not send the notification", exception);
            }

            sentCount += batchResponse.getSuccessCount();
            failedCount += batchResponse.getFailureCount();
            for (int index = 0; index < batchResponse.getResponses().size(); index++) {
                var response = batchResponse.getResponses().get(index);
                if (response.isSuccessful()) {
                    continue;
                }

                FirebaseMessagingException exception = response.getException();
                MessagingErrorCode errorCode = exception == null ? null : exception.getMessagingErrorCode();

                if (errorCode == MessagingErrorCode.UNREGISTERED || errorCode == MessagingErrorCode.INVALID_ARGUMENT) {
                    invalidTokens.add(tokenBatch.get(index));
                } else {
                    log.warn("FCM delivery failed for userId={} errorCode={}", userId, errorCode, exception);
                }
            }
        }

        invalidTokens.forEach(token -> deviceTokenRepository.deleteByUserIdAndToken(userId, token));

        if (sentCount == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Firebase could not deliver the notification to any registered device");
        }

        UserNotification notification =
                UserNotification.builder()
                        .userId(userId)
                        .notificationType(request.getNotificationType())
                        .title(request.getTitle())
                        .body(request.getBody())
                        .dataJson(serializeData(request.getData()))
                        .read(false)
                        .build();
        UserNotification savedNotification = userNotificationRepository.save(notification);

        return new TestNotificationResponse(savedNotification.getId(), sentCount, failedCount);
    }

    private String serializeData(Map<String, String> data) {
        if (DataUtil.isNullOrEmpty(data)) {
            return null;
        }

        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Notification data could not be serialized", exception);
        }
    }
}
