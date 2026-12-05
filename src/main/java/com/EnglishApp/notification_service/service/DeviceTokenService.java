package com.EnglishApp.notification_service.service;

import com.EnglishApp.notification_service.common.DateUtils;
import com.EnglishApp.notification_service.common.Const;
import com.EnglishApp.notification_service.domain.dto.DeviceTokenRequest;
import com.EnglishApp.notification_service.domain.dto.DeviceTokenResponse;
import com.EnglishApp.notification_service.domain.model.DeviceToken;
import com.EnglishApp.notification_service.repo.DeviceTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DeviceTokenService {
    private final DeviceTokenRepository deviceTokenRepository;

    @Transactional
    public DeviceTokenResponse register(Long userId, DeviceTokenRequest request) {
        LocalDateTime now = DateUtils.now();
        DeviceToken token = deviceTokenRepository.findByToken(request.token())
                .orElseGet(() -> DeviceToken.builder()
                        .token(request.token())
                        .createdAt(now)
                        .build());

        token.setUserId(userId);
        token.setPlatform(request.platform().toUpperCase(Locale.ROOT));
        token.setStatus(Const.ACTIVE_STATUS);
        token.setLastUsedAt(now);
        token.setUpdatedAt(now);

        DeviceToken savedToken = deviceTokenRepository.save(token);
        return new DeviceTokenResponse(
                savedToken.getId(),
                savedToken.getPlatform(),
                savedToken.getStatus() == 2
        );
    }

    @Transactional
    public void unregister(Long userId, String token) {
        deviceTokenRepository.deleteByUserIdAndToken(userId, token);
    }
}
