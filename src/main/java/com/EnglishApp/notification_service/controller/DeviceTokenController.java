package com.EnglishApp.notification_service.controller;

import com.EnglishApp.notification_service.domain.dto.DeviceTokenDeleteRequest;
import com.EnglishApp.notification_service.domain.dto.DeviceTokenRequest;
import com.EnglishApp.notification_service.domain.dto.DeviceTokenResponse;
import com.EnglishApp.notification_service.service.AuthenticatedUserService;
import com.EnglishApp.notification_service.service.DeviceTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications")
public class DeviceTokenController {
    private final DeviceTokenService deviceTokenService;
    private final AuthenticatedUserService authenticatedUserService;

    @PostMapping("/device-tokens")
    @ResponseStatus(HttpStatus.OK)
    public DeviceTokenResponse registerToken(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DeviceTokenRequest request
    ) {
        return deviceTokenService.register(authenticatedUserService.getUserId(jwt), request);
    }

    @DeleteMapping("/device-tokens")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unregisterToken(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DeviceTokenDeleteRequest request
    ) {
        deviceTokenService.unregister(authenticatedUserService.getUserId(jwt), request.token());
    }
}
