package com.EnglishApp.notification_service.service.impl;

import com.EnglishApp.notification_service.common.Const;
import com.EnglishApp.notification_service.common.DateUtils;
import com.EnglishApp.notification_service.domain.dto.PushNotificationRequest;
import com.EnglishApp.notification_service.domain.dto.StreakReminderCandidate;
import com.EnglishApp.notification_service.domain.dto.TestNotificationResponse;
import com.EnglishApp.notification_service.domain.dto.NotificationMessageTemplate;
import com.EnglishApp.notification_service.domain.dto.NotificationJobResponse;
import com.EnglishApp.notification_service.repo.NotificationDeliveryRepository;
import com.EnglishApp.notification_service.repo.NotificationScheduleRepository;
import com.EnglishApp.notification_service.service.FirebasePushService;
import com.EnglishApp.notification_service.service.NotificationTemplateService;
import com.EnglishApp.notification_service.service.StreakReminderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class StreakReminderServiceImpl implements StreakReminderService {
    private final NotificationScheduleRepository reminderRepository;
    private final FirebasePushService firebasePushService;
    private final NotificationDeliveryRepository deliveryRepository;
    private final NotificationTemplateService templateService;
    private final Clock clock;

    @Value("${app.jobs.streak.catch-up-window:PT1H}")
    private Duration catchUpWindow;

    // DATETIME in the learning schema contains the learning service's local wall time.
    @Value("${app.jobs.streak.learning-timezone:Asia/Ho_Chi_Minh}")
    private String learningTimezone;

    @Override
    public NotificationJobResponse sendDueReminders() {
        List<StreakReminderCandidate> candidates = reminderRepository.findCandidates();
        NotificationJobResponse result = NotificationJobResponse.builder()
                .scannedScheduleCount(candidates.size())
                .build();
        log.info("Streak reminder scan started candidates={}", candidates.size());
        for (StreakReminderCandidate candidate : candidates) {
            try {
                if (sendIfDue(candidate)) {
                    result.setSentReminderCount(result.getSentReminderCount() + 1);
                } else {
                    result.setSkippedScheduleCount(result.getSkippedScheduleCount() + 1);
                }
            } catch (Exception exception) {
                result.setFailedScheduleCount(result.getFailedScheduleCount() + 1);
                log.error("Streak reminder failed scheduleId={} userId={}", candidate.getScheduleId(), candidate.getUserId(), exception);
            }
        }
        log.info("Streak reminder scan finished result={}", result);
        return result;
    }

    private boolean sendIfDue(StreakReminderCandidate candidate) {
        ZoneId userZone = DateUtils.parseZoneId(candidate.getTimezone());
        ZonedDateTime now = clock.instant().atZone(userZone);
        LocalDate date = now.toLocalDate();
        ZonedDateTime scheduled = date.atTime(candidate.getReminderTime()).atZone(userZone);
        if (scheduled.isAfter(now) || scheduled.isBefore(now.minus(catchUpWindow))) {
            return false;
        }

        ZoneId learningZone = DateUtils.parseZoneId(learningTimezone);
        // Gamification records streak days in the Vietnam time zone.
        ZoneId streakZone = DateUtils.parseZoneId(Const.TIME_ZONE);
        LocalDate activityDate = now.withZoneSameInstant(streakZone).toLocalDate();
        LocalDateTime start = activityDate.atStartOfDay(streakZone)
                .withZoneSameInstant(learningZone).toLocalDateTime();
        LocalDateTime end = activityDate.plusDays(1).atStartOfDay(streakZone)
                .withZoneSameInstant(learningZone).toLocalDateTime();
        if (reminderRepository.hasStudiedOnDate(candidate.getUserId(), activityDate, start, end)) {
            return false;
        }

        NotificationMessageTemplate template = templateService.resolve(Const.STREAK, candidate.getReminderTime());
        String owner = UUID.randomUUID().toString();
        if (!deliveryRepository.claim(candidate.getUserId(), Const.STREAK, date, candidate.getReminderTime(), owner)) {
            return false;
        }
        try {
            // Recheck after claiming because the user may have just finished a session.
            if (reminderRepository.hasStudiedOnDate(candidate.getUserId(), activityDate, start, end)) {
                deliveryRepository.finish(owner, Const.REMINDER_SKIPPED, null);
                return false;
            }
            TestNotificationResponse result = firebasePushService.send(candidate.getUserId(),
                    PushNotificationRequest.builder()
                            .notificationType(Const.STREAK)
                            .title(template.getTitle())
                            .body(template.getBody())
                            .data(Map.of("source", "scheduler", "type", Const.STREAK,
                                    "date", date.toString(), "reminderTime", candidate.getReminderTime().toString()))
                            .build());
            deliveryRepository.finish(owner, Const.REMINDER_SENT, result.notificationId());
            log.info("Streak reminder sent userId={} date={} time={} notificationId={} sentCount={} failedCount={}",
                    candidate.getUserId(), date, candidate.getReminderTime(), result.notificationId(),
                    result.sentCount(), result.failedCount());
            return true;
        } catch (Exception exception) {
            deliveryRepository.finish(owner, Const.REMINDER_FAILED, null);
            throw exception;
        }
    }
}
