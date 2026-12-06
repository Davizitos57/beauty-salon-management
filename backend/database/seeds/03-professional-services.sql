INSERT INTO professional_service (
    id,
    professional_id,
    service_id
)
SELECT
    md5(
        'elisete:professional-service:'
        || p.id::text
        || ':'
        || s.id::text
    )::uuid,
    p.id,
    s.id
FROM professionales p
CROSS JOIN services s
WHERE (
    (
        p.id = md5('elisete:professional:01')::uuid
        AND s.category = 'HAIR'
    )
    OR
    (
        p.id = md5('elisete:professional:02')::uuid
        AND s.category IN (
            'NAILS',
            'EYEBROW',
            'AESTHETIC'
        )
    )
)
AND NOT EXISTS (
    SELECT 1
    FROM professional_service ps
    WHERE ps.professional_id = p.id
      AND ps.service_id = s.id
)
ON CONFLICT DO NOTHING;