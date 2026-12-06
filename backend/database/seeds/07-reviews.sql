WITH avaliacoes (
    codigo,
    agendamento,
    nota,
    comentario
) AS (
    VALUES
        (
            '01', 1, 5,
            'Adorei o atendimento da Juliana! Ela respeitou o comprimento que eu pedi e meu cabelo ficou muito mais macio depois da hidratação.'
        ),
        (
            '02', 2, 5,
            'A Mariana foi muito cuidadosa com as minhas unhas. O acabamento ficou impecável e o esmalte durou bastante.'
        ),
        (
            '03', 3, 4,
            'Gostei muito do resultado da tintura e da escova. Fui bem atendida e pretendo voltar outras vezes.'
        ),
        (
            '04', 4, 5,
            'Minhas sobrancelhas ficaram lindas e naturais, exatamente como eu queria. Atendimento muito atencioso.'
        ),
        (
            '05', 5, 4,
            'O alisamento ficou ótimo e diminuiu bastante o volume do meu cabelo. Gostei do cuidado durante todo o procedimento.'
        ),
        (
            '06', 6, 3,
            'Gostei da limpeza de pele e dos produtos utilizados, mas achei que o atendimento poderia ter começado um pouco mais cedo.'
        )
),

atendimentos AS (
    SELECT
        a.id,
        MAX(i.end_date_time) AS finalizado_em
    FROM appointments a
    JOIN appointment_items i
        ON i.appointment_id = a.id
    WHERE a.status = 'CONCLUDED'
    GROUP BY a.id
)

INSERT INTO reviews (
    id,
    appointment_id,
    nota,
    comentario,
    data_postagem
)
SELECT
    md5('elisete:review:' || r.codigo)::uuid,
    a.id,
    r.nota,
    r.comentario,
    LEAST(
        a.finalizado_em::date + 1,
        (CURRENT_TIMESTAMP AT TIME ZONE
            'America/Sao_Paulo')::date
    )
FROM avaliacoes r
JOIN atendimentos a
    ON a.id = md5(
        'elisete:appointment:' || r.agendamento
    )::uuid
WHERE NOT EXISTS (
    SELECT 1
    FROM reviews existente
    WHERE existente.appointment_id = a.id
)
ON CONFLICT DO NOTHING;