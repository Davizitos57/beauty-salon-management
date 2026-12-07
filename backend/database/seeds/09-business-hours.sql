INSERT INTO business_hours (
    day_of_week,
    is_open,
    start_time,
    end_time
)
VALUES
    ('MONDAY',    false, NULL, NULL),
    ('TUESDAY',   true, '08:00'::time, '18:00'::time),
    ('WEDNESDAY', true, '08:00'::time, '18:00'::time),
    ('THURSDAY',  true, '08:00'::time, '18:00'::time),
    ('FRIDAY',    true, '08:00'::time, '18:00'::time),
    ('SATURDAY',  true, '08:00'::time, '18:00'::time),
    ('SUNDAY',    false, NULL, NULL)
ON CONFLICT (day_of_week) DO NOTHING;