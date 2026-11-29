package com.EnglishApp.notification_service.controller;

import com.EnglishApp.notification_service.domain.dto.DeviceTokenDeleteRequest;
import com.EnglishApp.notification_service.domain.dto.DeviceTokenRequest;
import com.EnglishApp.notification_service.domain.dto.DeviceTokenResponse;
import com.EnglishApp.notification_service.domain.dto.TestNotificationRequest;
import com.EnglishApp.notification_service.domain.dto.TestNotificationResponse;
import com.EnglishApp.notification_service.service.DeviceTokenService;
import com.EnglishApp.notification_service.service.FirebasePushService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications")
public class DeviceTokenController {
    private final DeviceTokenService deviceTokenService;
    private final FirebasePushService firebasePushService;

    @Value("${app.test-auth.enabled:false}")
    private boolean testAuthEnabled;

    @PostMapping("/device-tokens")
    @ResponseStatus(HttpStatus.OK)
    public DeviceTokenResponse registerToken(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DeviceTokenRequest request
    ) {
        return deviceTokenService.register(authenticatedUserId(jwt), request);
    }

    @DeleteMapping("/device-tokens")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unregisterToken(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DeviceTokenDeleteRequest request
    ) {
        deviceTokenService.unregister(authenticatedUserId(jwt), request.token());
    }

    @PostMapping("/test")
    public TestNotificationResponse sendTestNotification(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TestNotificationRequest request
    ) {
        return firebasePushService.sendTest(authenticatedUserId(jwt), request);
    }

    private long authenticatedUserId(Jwt jwt) {
        if (testAuthEnabled) {
            return 1L;
        }
        if (jwt == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        Object claim = jwt.getClaims().get("userId");
        if (claim instanceof Number number && number.longValue() > 0) {
            return number.longValue();
        }
        if (claim instanceof String value) {
            try {
                long userId = Long.parseLong(value);
                if (userId > 0) {
                    return userId;
                }
            } catch (NumberFormatException ignored) {
                // The access token does not contain a valid userId claim.
            }
        }
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authenticated access token does not contain a valid userId"
        );
    }
}
