package com.EnglishApp.notification_service.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalTime;

@Data
@AllArgsConstructor
public class StreakReminderCandidate {
    private Long scheduleId;
    private Long userId;
    private LocalTime reminderTime;
    private String timezone;
}
