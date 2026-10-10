START TRANSACTION;

INSERT IGNORE INTO notification_types (
    code,
    name,
    description,
    group_code,
    group_name,
    is_configurable,
    default_enabled,
    status
) VALUES
    ('REVIEW_REMINDER', 'Nhắc ôn tập', 'Nhắc người dùng ôn lại từ vựng đã học.', 'LEARNING', 'Học tập', TRUE, TRUE, 2),
    ('STREAK', 'Nhắc duy trì streak', 'Nhắc người dùng duy trì chuỗi ngày học.', 'LEARNING', 'Học tập', TRUE, TRUE, 2),
    ('QUEST', 'Nhiệm vụ', 'Cập nhật nhiệm vụ học tập.', 'LEARNING', 'Học tập', TRUE, TRUE, 2),
    ('ACHIEVEMENT', 'Thành tích & huy hiệu', 'Thông báo thành tích và huy hiệu mới.', 'LEARNING', 'Học tập', TRUE, TRUE, 2),
    ('GROUP', 'Hoạt động nhóm', 'Cập nhật hoạt động nhóm học tập.', 'SOCIAL', 'Xã hội', TRUE, TRUE, 2),
    ('SOCIAL', 'Bình luận & tương tác', 'Thông báo bình luận và tương tác.', 'SOCIAL', 'Xã hội', TRUE, TRUE, 2),
    ('SYSTEM', 'Thông báo hệ thống', 'Thông tin vận hành và cập nhật ứng dụng.', 'SYSTEM', 'Hệ thống', TRUE, TRUE, 2);

INSERT IGNORE INTO user_notification_settings (
    user_id,
    push_enabled,
    timezone
)
VALUES (1, TRUE, 'Asia/Ho_Chi_Minh');

INSERT INTO notification_preferences (
    user_id,
    channel,
    category,
    is_enabled
)
SELECT
    1,
    'PUSH',
    notification_types.code,
    notification_types.default_enabled
FROM notification_types
LEFT JOIN notification_preferences existing_preference
    ON existing_preference.user_id = 1
   AND existing_preference.channel = 'PUSH'
   AND existing_preference.category = notification_types.code
WHERE notification_types.status = 2
  AND existing_preference.id IS NULL;

INSERT INTO notification_schedules (
    user_id,
    notification_type,
    reminder_time,
    is_enabled
)
SELECT
    reminder_defaults.user_id,
    reminder_defaults.notification_type,
    reminder_defaults.reminder_time,
    COALESCE(preference.is_enabled, TRUE)
FROM (
    SELECT 1 AS user_id, 'REVIEW_REMINDER' AS notification_type, CAST('19:00:00' AS TIME) AS reminder_time
    UNION ALL
    SELECT 1, 'STREAK', CAST('20:00:00' AS TIME)
) reminder_defaults
LEFT JOIN notification_schedules existing_schedule
    ON existing_schedule.user_id = reminder_defaults.user_id
   AND existing_schedule.notification_type = reminder_defaults.notification_type
LEFT JOIN notification_preferences preference
    ON preference.user_id = reminder_defaults.user_id
   AND preference.channel = 'PUSH'
   AND preference.category = reminder_defaults.notification_type
WHERE existing_schedule.id IS NULL;

COMMIT;

SELECT user_id, push_enabled, timezone
FROM user_notification_settings
WHERE user_id = 1;

SELECT channel, category, is_enabled
FROM notification_preferences
WHERE user_id = 1
ORDER BY channel, category;

SELECT notification_type, reminder_time, is_enabled
FROM notification_schedules
WHERE user_id = 1
ORDER BY notification_type, reminder_time;
