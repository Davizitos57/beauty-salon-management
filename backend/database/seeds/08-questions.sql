WITH duvidas (
    codigo,
    cliente,
    pergunta,
    resposta,
    status,
    dias_envio,
    dias_resposta
) AS (
    VALUES
        (
            '01', '01',
            'Qual é a duração média de uma hidratação capilar?',
            'A hidratação capilar dura aproximadamente 45 minutos.',
            'ANSWERED', 7, 6
        ),
        (
            '02', '02',
            'Vocês atendem aos sábados?',
            'Sim! Atendemos aos sábados mediante agendamento.',
            'ANSWERED', 6, 5
        ),
        (
            '03', '03',
            'É possível fazer a tintura e a escova no mesmo dia?',
            'Sim! Você pode selecionar os dois serviços no mesmo agendamento.',
            'ANSWERED', 5, 4
        ),
        (
            '04', '05',
            'Preciso lavar o cabelo antes de fazer o alisamento?',
            'Recomendamos conversar com a profissional antes do procedimento para receber as orientações adequadas.',
            'ANSWERED', 4, 3
        ),
        (
            '05', '06',
            'A limpeza de pele é indicada para quem tem pele sensível?',
            NULL,
            'PENDING', 3, NULL
        ),
        (
            '06', '08',
            'Posso levar meu próprio esmalte para fazer as unhas?',
            NULL,
            'PENDING', 2, NULL
        ),
        (
            '07', '09',
            'Qual é a diferença entre o alisamento simples e o complexo?',
            NULL,
            'PENDING', 1, NULL
        ),
        (
            '08', '10',
            'Vocês aceitam pagamento por Pix?',
            NULL,
            'PENDING', 0, NULL
        )
)

INSERT INTO questions (
    id,
    client_id,
    contact_name,
    contact_phone,
    contact_email,
    pergunta,
    resposta,
    status,
    data_envio,
    data_resposta
)
SELECT
    md5('elisete:question:' || d.codigo)::uuid,
    c.id,
    c.name,
    c.cellphone_number,
    c.email,
    d.pergunta,
    d.resposta,
    d.status,

    (CURRENT_TIMESTAMP AT TIME ZONE
        'America/Sao_Paulo')::date - d.dias_envio,

    CASE
        WHEN d.dias_resposta IS NOT NULL THEN
            (CURRENT_TIMESTAMP AT TIME ZONE
                'America/Sao_Paulo')::date - d.dias_resposta
        ELSE NULL
    END

FROM duvidas d
JOIN clients c
    ON c.id = md5(
        'elisete:client:' || d.cliente
    )::uuid
ON CONFLICT DO NOTHING;