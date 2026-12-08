package com.EnglishApp.notification_service.service.impl;

import com.EnglishApp.notification_service.common.Const;
import com.EnglishApp.notification_service.domain.dto.PushNotificationRequest;
import com.EnglishApp.notification_service.domain.dto.StreakReminderCandidate;
import com.EnglishApp.notification_service.domain.dto.TestNotificationResponse;
import com.EnglishApp.notification_service.domain.dto.NotificationMessageTemplate;
import com.EnglishApp.notification_service.domain.dto.NotificationJobResponse;
import com.EnglishApp.notification_service.repo.NotificationDeliveryRepository;
import com.EnglishApp.notification_service.repo.NotificationScheduleRepository;
import com.EnglishApp.notification_service.service.FirebasePushService;
import com.EnglishApp.notification_service.service.NotificationTemplateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StreakReminderServiceImplTests {
    @Mock
    private NotificationScheduleRepository repository;
    @Mock
    private FirebasePushService pushService;
    @Mock
    private NotificationDeliveryRepository deliveryRepository;
    @Mock
    private NotificationTemplateService templateService;

    private StreakReminderServiceImpl service;
    private StreakReminderCandidate candidate;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-07T06:00:00Z"), ZoneId.of("UTC"));
        service = new StreakReminderServiceImpl(repository, pushService, deliveryRepository, templateService, clock);
        ReflectionTestUtils.setField(service, "catchUpWindow", Duration.ofDays(2));
        ReflectionTestUtils.setField(service, "learningTimezone", "UTC");
        candidate = new StreakReminderCandidate(10L, 1L, LocalTime.MIDNIGHT, Const.TIME_ZONE);
        when(repository.findCandidates()).thenReturn(List.of(candidate));
    }

    @Test
    void skipsUserWithStreakOrCompletedPracticeAndConvertsVietnamDayToLearningDatabaseTime() {
        when(repository.hasStudiedOnDate(eq(1L), any(), any(), any())).thenReturn(true);

        NotificationJobResponse result = service.sendDueReminders();
        assertEquals(1, result.getScannedScheduleCount());
        assertEquals(1, result.getSkippedScheduleCount());
        assertEquals(0, result.getSentReminderCount());
        assertEquals(0, result.getFailedScheduleCount());

        LocalDate date = LocalDate.of(2026, 12, 7);
        verify(repository).hasStudiedOnDate(1L, date, date.atStartOfDay().minusHours(7),
                date.plusDays(1).atStartOfDay().minusHours(7));
        verifyNoInteractions(pushService);
        verifyNoInteractions(deliveryRepository, templateService);
    }

    @Test
    void sendsStreakTypeAndRecordsNotificationAfterSuccessfulClaim() {
        when(deliveryRepository.claim(any(), eq(Const.STREAK), any(), any(), any())).thenReturn(true);
        when(templateService.resolve(eq(Const.STREAK), any()))
                .thenReturn(new NotificationMessageTemplate("Nhắc streak", "Học hôm nay nhé!"));
        when(pushService.send(eq(1L), any())).thenReturn(new TestNotificationResponse(100L, 2, 1));

        service.sendDueReminders();

        ArgumentCaptor<PushNotificationRequest> request = ArgumentCaptor.forClass(PushNotificationRequest.class);
        verify(pushService).send(eq(1L), request.capture());
        assertEquals(Const.STREAK, request.getValue().getNotificationType());
        assertEquals("Nhắc streak", request.getValue().getTitle());
        assertEquals("scheduler", request.getValue().getData().get("source"));
        verify(deliveryRepository).finish(anyString(), eq(Const.REMINDER_SENT), eq(100L));
    }

    @Test
    void skipsClaimedOrPreviouslySentSlot() {
        when(deliveryRepository.claim(any(), eq(Const.STREAK), any(), any(), any())).thenReturn(false);

        service.sendDueReminders();

        verifyNoInteractions(pushService);
    }

    @Test
    void rechecksStudyCompletionAfterClaim() {
        when(repository.hasStudiedOnDate(eq(1L), any(), any(), any())).thenReturn(false, true);
        when(deliveryRepository.claim(any(), eq(Const.STREAK), any(), any(), any())).thenReturn(true);

        service.sendDueReminders();

        verifyNoInteractions(pushService);
        verify(deliveryRepository).finish(anyString(), eq(Const.REMINDER_SKIPPED), isNull());
    }

    @Test
    void recordsFailedDeliveryForRetryWithoutStoppingScan() {
        StreakReminderCandidate next = new StreakReminderCandidate(11L, 2L, LocalTime.MIDNIGHT, Const.TIME_ZONE);
        when(repository.findCandidates()).thenReturn(List.of(candidate, next));
        when(deliveryRepository.claim(any(), eq(Const.STREAK), any(), any(), any())).thenReturn(true);
        when(templateService.resolve(eq(Const.STREAK), any()))
                .thenReturn(new NotificationMessageTemplate("Nhắc streak", "Học hôm nay nhé!"));
        when(pushService.send(eq(1L), any())).thenThrow(new IllegalStateException("FCM unavailable"));
        when(pushService.send(eq(2L), any())).thenReturn(new TestNotificationResponse(101L, 1, 0));

        NotificationJobResponse result = service.sendDueReminders();
        assertEquals(2, result.getScannedScheduleCount());
        assertEquals(1, result.getSentReminderCount());
        assertEquals(1, result.getFailedScheduleCount());
        assertEquals(0, result.getSkippedScheduleCount());

        verify(deliveryRepository).finish(anyString(), eq(Const.REMINDER_FAILED), isNull());
        verify(deliveryRepository).finish(anyString(), eq(Const.REMINDER_SENT), eq(101L));
    }

    @Test
    void skipsSlotsOutsideCatchUpWindow() {
        ReflectionTestUtils.setField(service, "catchUpWindow", Duration.ZERO);

        service.sendDueReminders();

        verifyNoInteractions(pushService);
        verify(repository, never()).hasStudiedOnDate(any(), any(), any(LocalDateTime.class), any(LocalDateTime.class));
    }

    @Test
    void choosesMessageByConfiguredSlotInsteadOfScanTimeAndClaimsEachSlot() {
        StreakReminderCandidate morning = new StreakReminderCandidate(12L, 1L, LocalTime.of(7, 0), Const.TIME_ZONE);
        StreakReminderCandidate noon = new StreakReminderCandidate(13L, 1L, LocalTime.of(12, 0), Const.TIME_ZONE);
        when(repository.findCandidates()).thenReturn(List.of(morning, noon));
        when(deliveryRepository.claim(any(), eq(Const.STREAK), any(), any(), any())).thenReturn(true);
        when(templateService.resolve(Const.STREAK, morning.getReminderTime()))
                .thenReturn(new NotificationMessageTemplate("Buổi sáng", "Lời nhắc buổi sáng"));
        when(templateService.resolve(Const.STREAK, noon.getReminderTime()))
                .thenReturn(new NotificationMessageTemplate("Buổi trưa", "Lời nhắc buổi trưa"));
        when(pushService.send(eq(1L), any())).thenReturn(new TestNotificationResponse(100L, 1, 0));

        service.sendDueReminders();

        ArgumentCaptor<PushNotificationRequest> requests = ArgumentCaptor.forClass(PushNotificationRequest.class);
        verify(pushService, times(2)).send(eq(1L), requests.capture());
        assertEquals(List.of("Buổi sáng", "Buổi trưa"), requests.getAllValues().stream()
                .map(PushNotificationRequest::getTitle).toList());
        verify(deliveryRepository).claim(eq(1L), eq(Const.STREAK), any(), eq(LocalTime.of(7, 0)), any());
        verify(deliveryRepository).claim(eq(1L), eq(Const.STREAK), any(), eq(LocalTime.of(12, 0)), any());
    }
}
