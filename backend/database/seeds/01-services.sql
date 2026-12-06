WITH catalogo (
    codigo,
    nome,
    descricao,
    preco,
    duracao,
    categoria,
    origem
) AS (
    VALUES

    (
        'corte',
        'Corte',
        'Corte de cabelo com acabamento personalizado.',
        70.00, 45, 'HAIR', 'REAL'
    ),
    (
        'massagem-capilar',
        'Massagem Capilar',
        'Massagem no couro cabeludo para cuidado e relaxamento.',
        60.00, 40, 'HAIR', 'REAL'
    ),
    (
        'alisamento-simples',
        'Alisamento Simples',
        'Procedimento de alisamento dos fios.',
        55.00, 90, 'HAIR', 'REAL'
    ),
    (
        'alisamento-complexo',
        'Alisamento Complexo',
        'Procedimento de alisamento com maior tempo de aplicação.',
        130.00, 180, 'HAIR', 'REAL'
    ),
    (
        'relaxamento',
        'Relaxamento',
        'Tratamento para relaxamento da estrutura dos fios.',
        55.00, 90, 'HAIR', 'REAL'
    ),
    (
        'relaxamento-escova',
        'Relaxamento com Escova',
        'Relaxamento capilar acompanhado de escovação.',
        180.00, 150, 'HAIR', 'REAL'
    ),
    (
        'hidratacao',
        'Hidratação Capilar',
        'Tratamento para hidratação e cuidado dos cabelos.',
        40.00, 45, 'HAIR', 'REAL'
    ),
    (
        'lavagem',
        'Lavagem Capilar',
        'Lavagem e higienização dos fios.',
        25.00, 20, 'HAIR', 'REAL'
    ),
    (
        'rolinho-secagem',
        'Rolinho / Secagem',
        'Modelagem dos fios com rolinhos e secagem.',
        40.00, 45, 'HAIR', 'REAL'
    ),
    (
        'escova-pequena',
        'Escova Pequena',
        'Escovação de cabelos curtos.',
        30.00, 30, 'HAIR', 'REAL'
    ),
    (
        'escova-media',
        'Escova Média',
        'Escovação de cabelos de comprimento médio.',
        35.00, 45, 'HAIR', 'REAL'
    ),
    (
        'escova-grande',
        'Escova Grande',
        'Escovação de cabelos longos.',
        40.00, 60, 'HAIR', 'REAL'
    ),
    (
        'prancha',
        'Prancha',
        'Finalização capilar utilizando prancha.',
        25.00, 25, 'HAIR', 'REAL'
    ),
    (
        'tintura',
        'Tintura - Mão de Obra',
        'Aplicação de tintura capilar. Valor referente à mão de obra.',
        30.00, 60, 'HAIR', 'REAL'
    ),
    (
        'banho-de-cor',
        'Banho de Cor',
        'Procedimento de tonalização e renovação da cor dos fios.',
        150.00, 60, 'HAIR', 'REAL'
    ),
    (
        'babyliss',
        'Babyliss',
        'Modelagem dos cabelos com cachos e finalização.',
        150.00, 60, 'HAIR', 'REAL'
    ),

    (
        'sobrancelhas',
        'Sobrancelhas',
        'Modelagem e cuidado das sobrancelhas.',
        40.00, 30, 'EYEBROW', 'REAL'
    ),

    (
        'depilacao-30',
        'Depilação por Parte - R$ 30',
        'Depilação de região corporal. Região a confirmar.',
        30.00, 30, 'AESTHETIC', 'PROVISORIO'
    ),
    (
        'depilacao-40',
        'Depilação por Parte - R$ 40',
        'Depilação de região corporal. Região a confirmar.',
        40.00, 40, 'AESTHETIC', 'PROVISORIO'
    ),
    (
        'maquiagem',
        'Maquiagem',
        'Maquiagem para eventos e ocasiões especiais.',
        120.00, 60, 'AESTHETIC', 'REAL'
    ),
    (
        'limpeza-de-pele',
        'Limpeza de Pele',
        'Procedimento estético de limpeza e cuidado da pele.',
        100.00, 60, 'AESTHETIC', 'REAL'
    ),

    (
        'manicure-pedicure',
        'Manicure e Pedicure',
        'Cuidados e esmaltação das unhas das mãos e dos pés.',
        50.00, 90, 'NAILS', 'REAL'
    ),

    (
        'manicure-tradicional',
        'Manicure Tradicional',
        'Cuidado das unhas das mãos com lixamento e esmaltação.',
        25.00, 40, 'NAILS', 'SUGESTAO'
    ),
    (
        'pedicure-tradicional',
        'Pedicure Tradicional',
        'Cuidado das unhas dos pés com lixamento e esmaltação.',
        30.00, 50, 'NAILS', 'SUGESTAO'
    ),
    (
        'esmaltacao-simples',
        'Esmaltação Simples',
        'Aplicação de esmalte tradicional nas unhas.',
        15.00, 20, 'NAILS', 'SUGESTAO'
    ),
    (
        'francesinha',
        'Francesinha',
        'Esmaltação com acabamento no estilo francesinha.',
        35.00, 50, 'NAILS', 'SUGESTAO'
    ),
    (
        'esmaltacao-gel',
        'Esmaltação em Gel',
        'Aplicação de esmaltação em gel.',
        50.00, 60, 'NAILS', 'SUGESTAO'
    ),
    (
        'spa-dos-pes',
        'Spa dos Pés',
        'Tratamento de cuidado e hidratação dos pés.',
        45.00, 50, 'NAILS', 'SUGESTAO'
    )
)

INSERT INTO services (
    id,
    name,
    description,
    observations,
    price,
    duration,
    category,
    is_popular,
    active
)
SELECT
    md5('elisete:service:' || c.codigo)::uuid,
    c.nome,
    c.descricao,
    CASE
        WHEN c.origem = 'SUGESTAO'
            THEN 'Serviço, preço e duração sugeridos. Confirmar com a proprietária.'
        WHEN c.origem = 'PROVISORIO'
            THEN 'Preço informado, mas região atendida ainda não definida.'
        ELSE
            'Serviço da tabela do salão. Duração estimada.'
    END,
    c.preco,
    c.duracao,
    c.categoria,
    false,
    c.codigo NOT IN (
        'depilacao-30',
        'depilacao-40',
        'esmaltacao-gel'
    )
FROM catalogo c
WHERE NOT EXISTS (
    SELECT 1
    FROM services s
    WHERE
        s.id = md5('elisete:service:' || c.codigo)::uuid
        OR lower(trim(s.name)) = lower(trim(c.nome))
)
ON CONFLICT (id) DO NOTHING;
