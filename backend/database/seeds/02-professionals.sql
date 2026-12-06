INSERT INTO professionales (
    id,
    name,
    email,
    password,
    cellphone_number,
    active,
    created_at
)
VALUES
(
    md5('elisete:professional:01')::uuid,
    'Juliana Pontes',
    'juliana.p123@salaoelisete.com.br',
    '!ACCOUNT_DISABLED',
    '31000000001',
    true,
    CURRENT_TIMESTAMP
),
(
    md5('elisete:professional:02')::uuid,
    'Mariana Alves',
    'mariana.alves121@salaoelisete.com.br',
    '!ACCOUNT_DISABLED',
    '31000000002',
    true,
    CURRENT_TIMESTAMP
)
ON CONFLICT DO NOTHING;