package com.EnglishApp.notification_service.service;

import com.EnglishApp.notification_service.domain.dto.DeviceTokenRequest;
import com.EnglishApp.notification_service.domain.dto.DeviceTokenResponse;

public interface DeviceTokenService {
    DeviceTokenResponse register(Long userId, DeviceTokenRequest request);

    void unregister(Long userId, String token);
}
