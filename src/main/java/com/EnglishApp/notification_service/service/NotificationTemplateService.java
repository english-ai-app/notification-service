package com.EnglishApp.notification_service.service;

import com.EnglishApp.notification_service.common.Const;
import com.EnglishApp.notification_service.common.DataUtil;
import com.EnglishApp.notification_service.common.DateUtils;
import com.EnglishApp.notification_service.domain.dto.NotificationMessageTemplate;
import com.EnglishApp.notification_service.repo.NotificationTemplateRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class NotificationTemplateService {
    private final NotificationTemplateRepository templateRepository;
    private final ObjectMapper objectMapper;

    public NotificationMessageTemplate resolve(String notificationType, LocalTime reminderTime) {
        String timeCode = DateUtils.formatCompactTime(reminderTime);
        String json = templateRepository.findTemplate(notificationType, timeCode)
                .orElseThrow(() -> new IllegalStateException(
                        "No active notification template for type=" + notificationType + " time=" + timeCode));
        try {
            NotificationMessageTemplate template = objectMapper.readValue(json, NotificationMessageTemplate.class);
            if (template == null || DataUtil.isNullOrEmpty(template.getTitle())
                    || DataUtil.isNullOrEmpty(template.getBody())
                    || template.getTitle().length() > Const.NOTIFICATION_TITLE_MAX_LENGTH
                    || template.getBody().length() > Const.NOTIFICATION_BODY_MAX_LENGTH) {
                throw new IllegalStateException("Invalid notification template for type=" + notificationType);
            }
            return template;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Invalid notification template JSON for type=" + notificationType, exception);
        }
    }
}
