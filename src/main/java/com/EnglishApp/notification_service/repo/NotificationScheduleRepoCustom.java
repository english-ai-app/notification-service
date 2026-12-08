package com.EnglishApp.notification_service.repo;

import com.EnglishApp.notification_service.domain.dto.StreakReminderCandidate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface NotificationScheduleRepoCustom {
    List<StreakReminderCandidate> findCandidates();

    boolean hasStudiedOnDate(Long userId, LocalDate activityDate, LocalDateTime start, LocalDateTime end);
}
