package com.EnglishApp.notification_service.controller;

import com.EnglishApp.notification_service.domain.dto.NotificationJobResponse;
import com.EnglishApp.notification_service.domain.dto.TestNotificationRequest;
import com.EnglishApp.notification_service.domain.dto.TestNotificationResponse;
import com.EnglishApp.notification_service.service.AuthenticatedUserService;
import com.EnglishApp.notification_service.service.FirebasePushService;
import com.EnglishApp.notification_service.service.StreakReminderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NtificationTestControllerTests {
    private StreakReminderService service;
    private FirebasePushService pushService;
    private AuthenticatedUserService authenticatedUserService;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(StreakReminderService.class);
        pushService = mock(FirebasePushService.class);
        authenticatedUserService = mock(AuthenticatedUserService.class);
        mvc = MockMvcBuilders.standaloneSetup(
                        new NtificationTestController(service, pushService, authenticatedUserService))
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @Test
    void triggersOneRealScanWithoutRequestBodyAndReturnsItsResult() throws Exception {
        when(service.sendDueReminders()).thenReturn(new NotificationJobResponse(3, 1, 1, 1));

        mvc.perform(post("/api/notifications/jobs/streak/test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scannedScheduleCount").value(3))
                .andExpect(jsonPath("$.sentReminderCount").value(1))
                .andExpect(jsonPath("$.skippedScheduleCount").value(1))
                .andExpect(jsonPath("$.failedScheduleCount").value(1));

        verify(service, times(1)).sendDueReminders();
    }

    @Test
    void sendsOriginalTestNotificationAtItsExistingPath() throws Exception {
        when(authenticatedUserService.getUserId(null)).thenReturn(7L);
        when(pushService.sendTest(7L, new TestNotificationRequest("Test", "Hello", null)))
                .thenReturn(new TestNotificationResponse(100L, 1, 0));

        mvc.perform(post("/api/notifications/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Test\",\"body\":\"Hello\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notificationId").value(100))
                .andExpect(jsonPath("$.sentCount").value(1));

        verify(pushService).sendTest(7L, new TestNotificationRequest("Test", "Hello", null));
        verifyNoInteractions(service);
    }

    @Test
    void validatesOriginalTestRequestBeforeSending() throws Exception {
        mvc.perform(post("/api/notifications/test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"body\":\"Hello\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(pushService, authenticatedUserService, service);
    }
}
