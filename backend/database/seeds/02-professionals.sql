CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO professionales (
    id,
    name,
    email,
    password,
    cellphone_number,
    active,
    must_change_password,
    created_at
)
VALUES
(
    md5('elisete:professional:01')::uuid,
    'Juliana Pontes',
    'juliana.p123@salaoelisete.com.br',
    crypt('12345678', gen_salt('bf', 12)),
    '31000000001',
    true,
    true,
    CURRENT_TIMESTAMP
),
(
    md5('elisete:professional:02')::uuid,
    'Mariana Alves',
    'mariana.alves121@salaoelisete.com.br',
    crypt('12345678', gen_salt('bf', 12)),
    '31000000002',
    true,
    true,
    CURRENT_TIMESTAMP
)
ON CONFLICT DO NOTHING;