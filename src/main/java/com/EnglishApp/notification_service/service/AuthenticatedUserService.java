package com.EnglishApp.notification_service.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthenticatedUserService {
    @Value("${app.test-auth.enabled:false}")
    private boolean testAuthEnabled;

    public long getUserId(Jwt jwt) {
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
