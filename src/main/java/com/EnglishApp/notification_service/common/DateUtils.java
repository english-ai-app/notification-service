package com.EnglishApp.notification_service.common;

import java.time.LocalDateTime;
import java.time.ZoneId;

public final class DateUtils {
    private DateUtils() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now();
    }

    public static ZoneId parseZoneId(String value) {
        return ZoneId.of(value);
    }
}
