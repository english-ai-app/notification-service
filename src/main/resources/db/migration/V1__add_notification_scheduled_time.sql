ALTER TABLE notification_preferences
    ADD COLUMN scheduled_time TIME NULL AFTER is_enabled;
