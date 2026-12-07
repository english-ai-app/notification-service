package com.EnglishApp.notification_service.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationJobResponse {
    private int scannedScheduleCount;
    private int sentReminderCount;
    private int skippedScheduleCount;
    private int failedScheduleCount;
}
