-- Planejamento dos agendamentos: dias de atendimento relativos à carga inicial.
CREATE TEMP TABLE seed_appointment_plan ON COMMIT DROP AS
WITH dados (codigo, cliente, profissional, dia, horario, status, observacao, servicos) AS (
    VALUES
        (1, '01', '01', -5, '09:00', 'CONCLUDED', 'Prefere manter o comprimento do cabelo.', ARRAY['corte', 'hidratacao']),
        (2, '02', '02', -4, '13:00', 'CONCLUDED', 'Esmalte em tom nude.', ARRAY['manicure-pedicure']),
        (3, '03', '01', -3, '09:00', 'CONCLUDED', 'Retocar a raiz e finalizar com escova.', ARRAY['tintura', 'escova-media']),
        (4, '04', '02', -2, '13:00', 'CONCLUDED', 'Manter o formato natural das sobrancelhas.', ARRAY['sobrancelhas', 'manicure-tradicional']),
        (5, '05', '01', -1, '08:00', 'CONCLUDED', 'Cabelo volumoso e com bastante frizz.', ARRAY['alisamento-complexo', 'prancha']),
        (6, '06', '02', -1, '13:00', 'CONCLUDED', NULL, ARRAY['limpeza-de-pele']),
        (7, '07', '01', -4, '09:00', 'DENIED', 'Cliente precisou cancelar por motivos pessoais.', ARRAY['escova-grande']),
        (8, '08', '02', -2, '09:00', 'DENIED', 'Cliente informou que não poderia comparecer.', ARRAY['pedicure-tradicional']),
        (9, '09', '01', 1, '08:00', 'CONFIRMED', 'Corte apenas das pontas.', ARRAY['corte', 'escova-pequena']),
        (10, '10', '02', 1, '13:00', 'CONFIRMED', 'Prefere esmalte vermelho.', ARRAY['manicure-pedicure']),
        (11, '11', '01', 2, '09:00', 'CONFIRMED', 'Renovar a tonalidade e hidratar os fios.', ARRAY['banho-de-cor', 'hidratacao']),
        (12, '12', '02', 2, '13:00', 'CONFIRMED', 'Maquiagem para uma confraternização.', ARRAY['maquiagem', 'sobrancelhas']),
        (13, '01', '01', 3, '08:00', 'CONFIRMED', NULL, ARRAY['relaxamento-escova']),
        (14, '02', '02', 3, '13:00', 'SCHEDULED', 'Remover o esmalte anterior.', ARRAY['manicure-tradicional', 'pedicure-tradicional']),
        (15, '03', '01', 4, '09:00', 'SCHEDULED', 'Couro cabeludo sensível.', ARRAY['massagem-capilar', 'lavagem']),
        (16, '04', '02', 4, '13:00', 'SCHEDULED', NULL, ARRAY['sobrancelhas']),
        (17, '05', '01', 5, '08:00', 'SCHEDULED', 'Alisar e finalizar os fios.', ARRAY['alisamento-simples', 'prancha']),
        (18, '06', '02', 5, '13:00', 'SCHEDULED', NULL, ARRAY['spa-dos-pes']),
        (19, '07', '01', 6, '09:00', 'RESCHEDULED', 'Horário alterado a pedido da cliente.', ARRAY['escova-media']),
        (20, '08', '02', 7, '13:00', 'RESCHEDULED', 'Cliente solicitou alteração da data.', ARRAY['manicure-pedicure'])
), referencia AS (
    SELECT CURRENT_TIMESTAMP AT TIME ZONE 'America/Sao_Paulo' AS agora
), dias_disponiveis AS (
    SELECT
        r.agora::date + g.deslocamento AS data,
        (SIGN(g.deslocamento) * ROW_NUMBER() OVER (
            PARTITION BY SIGN(g.deslocamento)
            ORDER BY ABS(g.deslocamento)
        ))::integer AS numero
    FROM referencia r
    CROSS JOIN generate_series(-30, 30) AS g(deslocamento)
    WHERE g.deslocamento <> 0
      AND EXTRACT(ISODOW FROM r.agora::date + g.deslocamento) BETWEEN 2 AND 6
)
SELECT
    d.codigo,
    md5('elisete:appointment:' || d.codigo)::uuid AS id,
    'AGD-SD' || translate(lpad(d.codigo::text, 4, '0'), '01', 'AB') AS reservation_code,
    md5('elisete:client:' || d.cliente)::uuid AS client_id,
    md5('elisete:professional:' || d.profissional)::uuid AS professional_id,
    dd.data + d.horario::time AS start_at,
    d.status,
    d.observacao,
    d.servicos,
    r.agora
FROM dados d
JOIN dias_disponiveis dd ON dd.numero = d.dia
CROSS JOIN referencia r;

-- Calcula a duração e os horários consecutivos dos itens.
CREATE TEMP TABLE seed_appointment_item_plan ON COMMIT DROP AS
WITH itens AS (
    SELECT
        p.id AS appointment_id,
        p.professional_id,
        p.start_at AS appointment_start,
        p.status AS appointment_status,
        u.ordem,
        s.id AS service_id,
        s.price,
        s.duration,
        COALESCE(SUM(s.duration) OVER (
            PARTITION BY p.id ORDER BY u.ordem
            ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING
        ), 0)::integer AS minutos_anteriores
    FROM seed_appointment_plan p
    CROSS JOIN LATERAL unnest(p.servicos) WITH ORDINALITY AS u(servico, ordem)
    JOIN services s ON s.id = md5('elisete:service:' || u.servico)::uuid
    JOIN professionales pro ON pro.id = p.professional_id
    WHERE s.active AND pro.active
      AND EXISTS (
          SELECT 1 FROM professional_service ps
          WHERE ps.professional_id = p.professional_id AND ps.service_id = s.id
      )
)
SELECT
    md5('elisete:appointment-item:' || i.appointment_id::text || ':' || i.ordem)::uuid AS id,
    i.appointment_id,
    i.professional_id,
    i.service_id,
    i.appointment_start + make_interval(mins => i.minutos_anteriores) AS start_at,
    i.appointment_start + make_interval(mins => i.minutos_anteriores + i.duration) AS end_at,
    i.duration,
    i.price,
    CASE i.appointment_status
        WHEN 'CONCLUDED' THEN 'CONCLUDED'
        WHEN 'CONFIRMED' THEN 'CONFIRMED'
        WHEN 'DENIED' THEN 'CANCELED'
        ELSE 'SCHEDULED'
    END AS status
FROM itens i;

-- Seleciona apenas agendamentos com todos os itens válidos e sem conflitos existentes.
CREATE TEMP TABLE seed_valid_appointments ON COMMIT DROP AS
SELECT
    p.*,
    resumo.last_end,
    LEAST(p.agora - INTERVAL '3 days', p.start_at - INTERVAL '14 days') AS created_at,
    LEAST(p.agora - INTERVAL '1 hour', p.start_at - INTERVAL '1 day') AS confirmed_at,
    CASE p.status
        WHEN 'CONCLUDED' THEN resumo.last_end
        WHEN 'CONFIRMED' THEN LEAST(p.agora - INTERVAL '1 hour', p.start_at - INTERVAL '1 day')
        WHEN 'DENIED' THEN p.start_at - INTERVAL '1 day'
        WHEN 'RESCHEDULED' THEN LEAST(p.agora - INTERVAL '1 day', p.start_at - INTERVAL '8 days')
        ELSE LEAST(p.agora - INTERVAL '3 days', p.start_at - INTERVAL '14 days')
    END AS last_update_at
FROM seed_appointment_plan p
JOIN clients c ON c.id = p.client_id
JOIN LATERAL (
    SELECT COUNT(*) AS quantidade, MAX(i.end_at) AS last_end
    FROM seed_appointment_item_plan i
    WHERE i.appointment_id = p.id
) resumo ON resumo.quantidade = cardinality(p.servicos)
WHERE NOT EXISTS (
    SELECT 1 FROM appointments a
    WHERE a.id = p.id OR a.reservation_code = p.reservation_code
)
AND NOT EXISTS (
    SELECT 1 FROM seed_appointment_item_plan i
    WHERE i.appointment_id = p.id
      AND NOT EXISTS (
          SELECT 1 FROM schedules s
          WHERE s.professional_id = i.professional_id
            AND s.active AND NOT s.blocked
            AND s.day_of_week = (ARRAY[
                'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY',
                'FRIDAY', 'SATURDAY', 'SUNDAY'
            ])[EXTRACT(ISODOW FROM i.start_at)::integer]
            AND i.start_at::date = i.end_at::date
            AND i.start_at::time >= s.start_time
            AND i.end_at::time <= s.end_time
      )
)
AND NOT EXISTS (
    SELECT 1 FROM seed_appointment_item_plan i
    JOIN appointment_items existente
      ON existente.professional_id = i.professional_id
     AND existente.start_date_time < i.end_at
     AND existente.end_date_time > i.start_at
    WHERE i.appointment_id = p.id
      AND i.status <> 'CANCELED' AND existente.status <> 'CANCELED'
);

-- Registra somente os agendamentos efetivamente inseridos nesta execução.
CREATE TEMP TABLE seed_inserted_appointments (id UUID PRIMARY KEY) ON COMMIT DROP;
WITH inseridos AS (
    INSERT INTO appointments (
        id, reservation_code, client_id, general_observation,
        created_at, last_update_at, status, reminder_sent_at, review_request_sent_at
    )
    SELECT id, reservation_code, client_id, observacao,
           created_at, last_update_at, status, NULL, NULL
    FROM seed_valid_appointments
    ON CONFLICT (id) DO NOTHING
    RETURNING id
)
INSERT INTO seed_inserted_appointments (id)
SELECT id FROM inseridos;

-- Itens dos novos agendamentos.
INSERT INTO appointment_items (
    id, appointment_id, service_id, professional_id,
    start_date_time, end_date_time, planned_duration, applied_price, status, observation
)
SELECT i.id, i.appointment_id, i.service_id, i.professional_id,
       i.start_at, i.end_at, i.duration, i.price, i.status, NULL
FROM seed_appointment_item_plan i
JOIN seed_inserted_appointments a ON a.id = i.appointment_id;

-- Histórico de criação.
INSERT INTO appointment_history (
    id, appointment_id, type, previous_status, new_status,
    previous_date, previous_time, new_date, new_time, descricao, changed_at
)
SELECT
    md5('elisete:history:' || p.id::text || ':created')::uuid,
    p.id, 'CREATED', NULL, 'SCHEDULED', NULL, NULL,
    CASE WHEN p.status = 'RESCHEDULED' THEN (p.start_at - INTERVAL '7 days')::date
         ELSE p.start_at::date END,
    p.start_at::time, 'Agendamento realizado.', p.created_at
FROM seed_valid_appointments p
JOIN seed_inserted_appointments a ON a.id = p.id;

-- Histórico de confirmação.
INSERT INTO appointment_history (
    id, appointment_id, type, previous_status, new_status, descricao, changed_at
)
SELECT
    md5('elisete:history:' || p.id::text || ':confirmed')::uuid,
    p.id, 'STATUS_CHANGED', 'SCHEDULED', 'CONFIRMED',
    'Agendamento confirmado.', p.confirmed_at
FROM seed_valid_appointments p
JOIN seed_inserted_appointments a ON a.id = p.id
WHERE p.status IN ('CONFIRMED', 'CONCLUDED');

-- Histórico de conclusão ou cancelamento.
INSERT INTO appointment_history (
    id, appointment_id, type, previous_status, new_status, descricao, changed_at
)
SELECT
    md5('elisete:history:' || p.id::text || ':final')::uuid,
    p.id, 'STATUS_CHANGED',
    CASE p.status WHEN 'CONCLUDED' THEN 'CONFIRMED' ELSE 'SCHEDULED' END,
    p.status,
    CASE p.status WHEN 'CONCLUDED' THEN 'Atendimento concluído com sucesso.'
         ELSE 'Agendamento cancelado a pedido da cliente.' END,
    p.last_update_at
FROM seed_valid_appointments p
JOIN seed_inserted_appointments a ON a.id = p.id
WHERE p.status IN ('CONCLUDED', 'DENIED');

-- Histórico de reagendamento.
INSERT INTO appointment_history (
    id, appointment_id, type, previous_status, new_status,
    previous_date, previous_time, new_date, new_time, descricao, changed_at
)
SELECT
    md5('elisete:history:' || p.id::text || ':rescheduled')::uuid,
    p.id, 'RESCHEDULED', 'SCHEDULED', 'RESCHEDULED',
    (p.start_at - INTERVAL '7 days')::date, p.start_at::time,
    p.start_at::date, p.start_at::time,
    'Horário alterado a pedido da cliente.', p.last_update_at
FROM seed_valid_appointments p
JOIN seed_inserted_appointments a ON a.id = p.id
WHERE p.status = 'RESCHEDULED';