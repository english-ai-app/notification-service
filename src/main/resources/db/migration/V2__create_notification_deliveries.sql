CREATE TABLE IF NOT EXISTS notification_deliveries (
    user_id BIGINT UNSIGNED NOT NULL,
    notification_type VARCHAR(32) NOT NULL,
    reminder_date DATE NOT NULL,
    reminder_time TIME NOT NULL,
    status VARCHAR(16) NOT NULL,
    owner VARCHAR(36) NOT NULL,
    attempts INT NOT NULL DEFAULT 1,
    claimed_at DATETIME NOT NULL,
    notification_id BIGINT UNSIGNED NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, notification_type, reminder_date, reminder_time),
    KEY idx_notification_delivery_owner (owner)
);

-- Preserve delivery history from deployments that already ran V1.
INSERT IGNORE INTO notification_deliveries
    (user_id, notification_type, reminder_date, reminder_time, status, owner,
     attempts, claimed_at, notification_id, created_at, updated_at)
SELECT user_id, 'STREAK', reminder_date, reminder_time, status, owner,
       attempts, claimed_at, notification_id, created_at, updated_at
FROM streak_reminder_deliveries;
