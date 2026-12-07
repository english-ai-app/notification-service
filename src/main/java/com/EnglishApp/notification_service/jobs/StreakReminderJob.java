package com.EnglishApp.notification_service.jobs;

import com.EnglishApp.notification_service.service.StreakReminderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.jobs.streak.enabled", havingValue = "true", matchIfMissing = true)
public class StreakReminderJob {
    private final StreakReminderService streakReminderService;

    @Scheduled(fixedDelayString = "${app.jobs.streak.interval:PT10M}", initialDelayString = "${app.jobs.streak.initial-delay:PT30S}")
    public void execute() {
        try {
            streakReminderService.sendDueReminders();
        } catch (Exception exception) {
            log.error("Streak reminder scan failed", exception);
        }
    }
}
