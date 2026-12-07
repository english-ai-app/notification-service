package com.EnglishApp.notification_service.common;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class DateUtils {
    private static final DateTimeFormatter COMPACT_TIME = DateTimeFormatter.ofPattern(Const.TEMPLATE_TIME_PATTERN);

    private DateUtils() {
    }

    public static LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of(Const.TIME_ZONE));
    }

    public static ZoneId parseZoneId(String value) {
        return ZoneId.of(value);
    }

    public static String formatCompactTime(LocalTime time) {
        return time.format(COMPACT_TIME);
    }
}
