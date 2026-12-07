INSERT INTO option_set (code, name, description, status)
SELECT 'NOTIFICATION_TEMPLATE_STREAK', 'Nội dung nhắc streak',
       'Code HHmm là giờ bắt đầu áp dụng, value là JSON title/body. Dùng giờ của mốc nhắc.', 1
WHERE NOT EXISTS (SELECT 1 FROM option_set WHERE code = 'NOTIFICATION_TEMPLATE_STREAK');

INSERT INTO option_set_value
    (option_set_id, code, value, data_type, label, sort_order, status)
SELECT s.id, defaults.code, defaults.value, 'JSON', defaults.label, defaults.sort_order, 1
FROM option_set s
JOIN (
    SELECT '0000' AS code,
           '{"title":"Giữ vững streak nhé!","body":"Hôm nay bạn chưa học. Hoàn thành một bài học để ghi nhận streak nhé!"}' AS value,
           'Từ 00:00' AS label, 0 AS sort_order
    UNION ALL
    SELECT '0700',
           '{"title":"Khởi động ngày mới!","body":"Dành vài phút học tiếng Anh buổi sáng để giữ streak hôm nay nhé!"}',
           'Từ 07:00', 1
    UNION ALL
    SELECT '1200',
           '{"title":"Đến giờ học buổi trưa!","body":"Hôm nay bạn chưa có streak. Tranh thủ giờ nghỉ để hoàn thành một bài học nhé!"}',
           'Từ 12:00', 2
    UNION ALL
    SELECT '1900',
           '{"title":"Đừng để lỡ streak hôm nay!","body":"Ngày sắp kết thúc rồi. Học ngay một bài để duy trì chuỗi ngày học nhé!"}',
           'Từ 19:00', 3
) defaults ON TRUE
WHERE s.code = 'NOTIFICATION_TEMPLATE_STREAK'
  AND NOT EXISTS (
      SELECT 1 FROM option_set_value v WHERE v.option_set_id = s.id AND v.code = defaults.code
  );
