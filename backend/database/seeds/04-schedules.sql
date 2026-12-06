WITH horarios (
    profissional,
    dia,
    inicio,
    fim
) AS (
    VALUES
        ('01', 'TUESDAY',   '08:00', '12:00'),
        ('01', 'TUESDAY',   '13:00', '18:00'),
        ('01', 'WEDNESDAY', '08:00', '12:00'),
        ('01', 'WEDNESDAY', '13:00', '18:00'),
        ('01', 'THURSDAY',  '08:00', '12:00'),
        ('01', 'THURSDAY',  '13:00', '18:00'),
        ('01', 'FRIDAY',    '08:00', '12:00'),
        ('01', 'FRIDAY',    '13:00', '18:00'),
        ('01', 'SATURDAY',  '08:00', '12:00'),
        ('01', 'SATURDAY',  '13:00', '18:00'),

        ('02', 'TUESDAY',   '08:00', '12:00'),
        ('02', 'TUESDAY',   '13:00', '18:00'),
        ('02', 'WEDNESDAY', '08:00', '12:00'),
        ('02', 'WEDNESDAY', '13:00', '18:00'),
        ('02', 'THURSDAY',  '08:00', '12:00'),
        ('02', 'THURSDAY',  '13:00', '18:00'),
        ('02', 'FRIDAY',    '08:00', '12:00'),
        ('02', 'FRIDAY',    '13:00', '18:00'),
        ('02', 'SATURDAY',  '08:00', '12:00'),
        ('02', 'SATURDAY',  '13:00', '18:00')
)
INSERT INTO schedules (
    id,
    professional_id,
    day_of_week,
    start_time,
    end_time,
    blocked,
    active
)
SELECT
    md5(
        'elisete:schedule:'
        || h.profissional
        || ':'
        || h.dia
        || ':'
        || h.inicio
    )::uuid,
    p.id,
    h.dia,
    h.inicio::time,
    h.fim::time,
    false,
    true
FROM horarios h
JOIN professionales p
    ON p.id = md5(
        'elisete:professional:' || h.profissional
    )::uuid
ON CONFLICT DO NOTHING;