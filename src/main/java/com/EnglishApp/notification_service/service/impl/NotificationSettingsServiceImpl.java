package com.EnglishApp.notification_service.service.impl;

import com.EnglishApp.notification_service.common.Const;
import com.EnglishApp.notification_service.common.DataUtil;
import com.EnglishApp.notification_service.common.DateUtils;
import com.EnglishApp.notification_service.domain.dto.NotificationSettingsRequest;
import com.EnglishApp.notification_service.domain.dto.NotificationSettingsResponse;
import com.EnglishApp.notification_service.domain.dto.NotificationTypePreferenceRequest;
import com.EnglishApp.notification_service.domain.dto.NotificationTypeSettingResponse;
import com.EnglishApp.notification_service.domain.model.NotificationPreference;
import com.EnglishApp.notification_service.domain.model.NotificationSchedule;
import com.EnglishApp.notification_service.domain.model.NotificationType;
import com.EnglishApp.notification_service.domain.model.UserNotificationSetting;
import com.EnglishApp.notification_service.repo.NotificationPreferenceRepository;
import com.EnglishApp.notification_service.repo.NotificationScheduleRepository;
import com.EnglishApp.notification_service.repo.NotificationTypeRepository;
import com.EnglishApp.notification_service.repo.UserNotificationSettingRepository;
import com.EnglishApp.notification_service.service.NotificationSettingsService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service("notificationSettingsService")
@RequiredArgsConstructor
public class NotificationSettingsServiceImpl implements NotificationSettingsService {
    private static final Map<String, LocalTime> DEFAULT_REMINDER_TIMES =
            Map.of(
                    "REVIEW_REMINDER", LocalTime.of(19, 0),
                    "STREAK", LocalTime.of(20, 0));

    private final NotificationPreferenceRepository preferenceRepository;
    private final NotificationScheduleRepository scheduleRepository;
    private final NotificationTypeRepository notificationTypeRepository;
    private final UserNotificationSettingRepository userSettingRepository;

    @Transactional
    @Override
    public NotificationSettingsResponse getSettings(long userId) {
        initializeUserSettings(userId);
        return buildSettingsResponse(userId);
    }

    private NotificationSettingsResponse buildSettingsResponse(long userId) {
        UserNotificationSetting userSetting =
                userSettingRepository
                        .findById(userId)
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "User notification settings were not initialized"));
        Map<String, NotificationPreference> preferences = findPreferences(userId);

        List<NotificationTypeSettingResponse> typeSettings =
                notificationTypeRepository
                        .findByStatusOrderByGroupCodeAscNameAsc(Const.ACTIVE_STATUS)
                        .stream()
                        .map(
                                type ->
                                        toSettingResponse(
                                                type, preferences.get(type.getCode()), userId))
                        .toList();

        return new NotificationSettingsResponse(
                Boolean.TRUE.equals(userSetting.getPushEnabled()),
                userSetting.getTimezone(),
                typeSettings);
    }

    @Transactional
    @Override
    public NotificationSettingsResponse updateSettings(
            long userId, NotificationSettingsRequest request) {
        validateTimezone(request.timezone());
        //        initializeUserSettings(userId);
        UserNotificationSetting userSetting =
                userSettingRepository
                        .findByUserIdForUpdate(userId)
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "User notification settings were not initialized"));

        Set<String> submittedCodes = new HashSet<>();
        for (NotificationTypePreferenceRequest typeRequest : request.notificationTypes()) {
            if (!submittedCodes.add(typeRequest.code())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate notification type: " + typeRequest.code());
            }
            NotificationType type =
                    notificationTypeRepository
                            .findByCode(typeRequest.code())
                            .filter(candidate -> candidate.getStatus() == Const.ACTIVE_STATUS)
                            .orElseThrow(
                                    () ->
                                            new ResponseStatusException(
                                                    HttpStatus.BAD_REQUEST,
                                                    "Unknown or inactive notification type: "
                                                            + typeRequest.code()));
            if (!Boolean.TRUE.equals(type.getConfigurable())) {
                continue;
            }
            updateTypePreference(userId, type, typeRequest);
        }

        userSetting.setPushEnabled(request.pushEnabled());
        userSetting.setTimezone(request.timezone());
        userSettingRepository.save(userSetting);
        return buildSettingsResponse(userId);
    }

    @Transactional
    @Override
    public NotificationSettingsResponse deleteReminderTime(
            long userId, String typeCode, LocalTime reminderTime) {
        userSettingRepository
                .findByUserIdForUpdate(userId)
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "User notification settings were not initialized"));

        if (!DEFAULT_REMINDER_TIMES.containsKey(typeCode)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Notification type does not support schedules: " + typeCode);
        }

        List<NotificationSchedule> schedules =
                scheduleRepository.findByUserIdAndNotificationTypeOrderByReminderTimeAsc(
                        userId, typeCode);
        boolean timeExists =
                schedules.stream()
                        .anyMatch(schedule -> schedule.getReminderTime().equals(reminderTime));
        boolean anotherTimeRemains =
                schedules.stream()
                        .anyMatch(schedule -> !schedule.getReminderTime().equals(reminderTime));

        if (!timeExists) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reminder time was not found");
        }
        if (!anotherTimeRemains) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one reminder time must remain for " + typeCode);
        }

        scheduleRepository.deleteByUserIdAndNotificationTypeAndReminderTime(
                userId, typeCode, reminderTime);
        return buildSettingsResponse(userId);
    }

    @Transactional
    @Override
    public void initializeUserSettings(long userId) {
        userSettingRepository
                .findById(userId)
                .orElseGet(
                        () ->
                                userSettingRepository.save(
                                        UserNotificationSetting.builder()
                                                .userId(userId)
                                                .pushEnabled(true)
                                                .timezone(Const.TIME_ZONE)
                                                .build()));

        Map<String, NotificationPreference> preferences = findPreferences(userId);
        List<NotificationType> lstType =
                notificationTypeRepository.findByStatusOrderByGroupCodeAscNameAsc(
                        Const.ACTIVE_STATUS);
        for (NotificationType type : lstType) {
            NotificationPreference preference = preferences.get(type.getCode());
            if (preference == null) {
                preference =
                        preferenceRepository.save(
                                NotificationPreference.builder()
                                        .userId(userId)
                                        .channel(Const.PUSH_CHANNEL)
                                        .category(type.getCode())
                                        .enabled(type.getDefaultEnabled())
                                        .build());
                preferences.put(type.getCode(), preference);
            }

            LocalTime defaultTime = DEFAULT_REMINDER_TIMES.get(type.getCode());
            List<NotificationSchedule> lstSchedule =
                    scheduleRepository.findByUserIdAndNotificationTypeOrderByReminderTimeAsc(
                            userId, type.getCode());
            if (defaultTime != null && DataUtil.isNullOrEmpty(lstSchedule)) {
                scheduleRepository.save(
                        NotificationSchedule.builder()
                                .userId(userId)
                                .notificationType(type.getCode())
                                .reminderTime(defaultTime)
                                .enabled(Boolean.TRUE.equals(preference.getEnabled()))
                                .build());
            }
        }
    }

    private void updateTypePreference(
            long userId, NotificationType type, NotificationTypePreferenceRequest request) {
        String code = type.getCode();
        boolean supportsSchedule = DEFAULT_REMINDER_TIMES.containsKey(code);
        List<LocalTime> reminderTimes = request.reminderTimes().stream().distinct().toList();

        if (!supportsSchedule && !reminderTimes.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Notification type does not support schedules: " + code);
        }
        if (supportsSchedule && reminderTimes.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "At least one reminder time is required for " + code);
        }
        if (reminderTimes.size() != request.reminderTimes().size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Reminder times must be unique for " + code);
        }

        NotificationPreference preference =
                preferenceRepository
                        .findByUserIdAndChannelAndCategory(userId, Const.PUSH_CHANNEL, code)
                        .orElseGet(
                                () ->
                                        NotificationPreference.builder()
                                                .userId(userId)
                                                .channel(Const.PUSH_CHANNEL)
                                                .category(code)
                                                .build());
        preference.setEnabled(request.enabled());
        preferenceRepository.save(preference);

        if (supportsSchedule) {
            Map<LocalTime, NotificationSchedule> existingByTime = new HashMap<>();
            List<NotificationSchedule> duplicateSchedules = new ArrayList<>();
            scheduleRepository
                    .findByUserIdAndNotificationTypeOrderByReminderTimeAsc(userId, code)
                    .forEach(
                            schedule -> {
                                if (existingByTime.putIfAbsent(schedule.getReminderTime(), schedule)
                                        != null) {
                                    duplicateSchedules.add(schedule);
                                }
                            });
            Set<LocalTime> requestedTimes = Set.copyOf(reminderTimes);

            List<NotificationSchedule> removedSchedules = new ArrayList<>(duplicateSchedules);
            removedSchedules.addAll(
                    existingByTime.entrySet().stream()
                            .filter(entry -> !requestedTimes.contains(entry.getKey()))
                            .map(Map.Entry::getValue)
                            .toList());
            if (!removedSchedules.isEmpty()) {
                scheduleRepository.deleteAll(removedSchedules);
                scheduleRepository.flush();
            }

            List<NotificationSchedule> addedSchedules = new java.util.ArrayList<>();
            for (LocalTime time : reminderTimes) {
                NotificationSchedule existing = existingByTime.get(time);
                if (existing != null) {
                    existing.setEnabled(request.enabled());
                } else {
                    addedSchedules.add(
                            NotificationSchedule.builder()
                                    .userId(userId)
                                    .notificationType(code)
                                    .reminderTime(time)
                                    .enabled(request.enabled())
                                    .build());
                }
            }
            if (!addedSchedules.isEmpty()) {
                scheduleRepository.saveAllAndFlush(addedSchedules);
            }
        }
    }

    private NotificationTypeSettingResponse toSettingResponse(
            NotificationType type, NotificationPreference preference, long userId) {
        List<LocalTime> reminderTimes =
                scheduleRepository
                        .findByUserIdAndNotificationTypeOrderByReminderTimeAsc(
                                userId, type.getCode())
                        .stream()
                        .map(NotificationSchedule::getReminderTime)
                        .toList();

        return new NotificationTypeSettingResponse(
                type.getCode(),
                type.getName(),
                type.getDescription(),
                type.getGroupCode(),
                type.getGroupName(),
                Boolean.TRUE.equals(type.getConfigurable()),
                preference == null
                        ? Boolean.TRUE.equals(type.getDefaultEnabled())
                        : Boolean.TRUE.equals(preference.getEnabled()),
                reminderTimes);
    }

    private Map<String, NotificationPreference> findPreferences(long userId) {
        Map<String, NotificationPreference> preferences = new HashMap<>();
        preferenceRepository
                .findByUserIdAndChannel(userId, Const.PUSH_CHANNEL)
                .forEach(preference -> preferences.put(preference.getCategory(), preference));
        return preferences;
    }

    private void validateTimezone(String timezone) {
        try {
            DateUtils.parseZoneId(timezone);
        } catch (DateTimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid timezone: " + timezone);
        }
    }
}
