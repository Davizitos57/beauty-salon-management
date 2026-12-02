
BEGIN;

DELETE FROM reviews              WHERE appointment_id::text LIKE 'd0000000-%';
DELETE FROM appointment_history  WHERE appointment_id::text LIKE 'd0000000-%';
DELETE FROM appointment_items    WHERE appointment_id::text LIKE 'd0000000-%';
DELETE FROM appointments         WHERE id::text LIKE 'd0000000-%';
DELETE FROM questions            WHERE client_id::text LIKE 'c0000000-%';
DELETE FROM emails               WHERE email_to LIKE '%@salao.test';
DELETE FROM schedules            WHERE id::text LIKE 'e0000000-%';
DELETE FROM professional_service WHERE id::text LIKE 'f0000000-%';
DELETE FROM clients              WHERE id::text LIKE 'c0000000-%';

INSERT INTO services (id, name, description, observations, price, duration, category, is_popular, active) VALUES
 ('a0000000-0000-4000-8000-000000000001', 'Corte feminino',        'Corte com lavagem e finalização',                'Chegar com o cabelo seco',  90.00,  60, 'HAIR',      true,  true),
 ('a0000000-0000-4000-8000-000000000002', 'Manicure e pedicure',   'Cutilagem, esmaltação e hidratação',             NULL,                        70.00,  45, 'NAILS',     true,  true),
 ('a0000000-0000-4000-8000-000000000003', 'Limpeza de pele',       'Limpeza profunda com extração e máscara',        'Evitar sol 24h antes',     150.00,  90, 'AESTHETIC', false, true),
 ('a0000000-0000-4000-8000-000000000004', 'Design de sobrancelha', 'Design com pinça e henna opcional',              NULL,                        45.00,  30, 'EYEBROW',   true,  true),
 ('a0000000-0000-4000-8000-000000000005', 'Escova modeladora',     'Escova com finalização e proteção térmica',      NULL,                        60.00,  40, 'HAIR',      false, true),
 ('a0000000-0000-4000-8000-000000000006', 'Coloração',             'Coloração completa com produtos profissionais',  'Teste de mecha recomendado',180.00, 120, 'HAIR',      true,  true),
 ('a0000000-0000-4000-8000-000000000007', 'Alongamento em gel',    'Alongamento de unhas em gel com esmaltação',     'Manutenção a cada 20 dias',140.00,  90, 'NAILS',     false, true),
 ('a0000000-0000-4000-8000-000000000008', 'Henna de sobrancelha',  'Aplicação de henna com fixação',                 NULL,                        35.00,  20, 'EYEBROW',   false, true),
 ('a0000000-0000-4000-8000-000000000009', 'Peeling de diamante',   'Esfoliação mecânica da pele (fora de catálogo)', NULL,                       120.00,  60, 'AESTHETIC', false, false)
ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, description = EXCLUDED.description,
    observations = EXCLUDED.observations, price = EXCLUDED.price, duration = EXCLUDED.duration,
    category = EXCLUDED.category, is_popular = EXCLUDED.is_popular, active = EXCLUDED.active;

INSERT INTO professionales (id, name, email, password, cellphone_number, active, created_at) VALUES
 ('b0000000-0000-4000-8000-000000000001', 'Elisete Fernandes', 'elisete@salao.test',  'dev-only', '31990000001', true,  now() - interval '400 days'),
 ('b0000000-0000-4000-8000-000000000002', 'Juliana Costa',     'juliana@salao.test',  'dev-only', '31990000002', true,  now() - interval '300 days'),
 ('b0000000-0000-4000-8000-000000000003', 'Patrícia Lima',     'patricia@salao.test', 'dev-only', '31990000003', true,  now() - interval '250 days'),
 ('b0000000-0000-4000-8000-000000000004', 'Renata Alves',      'renata@salao.test',   'dev-only', '31990000004', true,  now() - interval '200 days'),
 ('b0000000-0000-4000-8000-000000000005', 'Camila Rocha',      'camila@salao.test',   'dev-only', '31990000005', true,  now() - interval '120 days'),
 ('b0000000-0000-4000-8000-000000000006', 'Fernanda Dias',     'fernanda@salao.test', 'dev-only', '31990000006', false, now() - interval '500 days')
ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, email = EXCLUDED.email,
    cellphone_number = EXCLUDED.cellphone_number, active = EXCLUDED.active;

INSERT INTO professional_service (id, professional_id, service_id) VALUES
 ('f0000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000001'),
 ('f0000000-0000-4000-8000-000000000002', 'b0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000005'),
 ('f0000000-0000-4000-8000-000000000003', 'b0000000-0000-4000-8000-000000000002', 'a0000000-0000-4000-8000-000000000002'),
 ('f0000000-0000-4000-8000-000000000004', 'b0000000-0000-4000-8000-000000000002', 'a0000000-0000-4000-8000-000000000007'),
 ('f0000000-0000-4000-8000-000000000005', 'b0000000-0000-4000-8000-000000000003', 'a0000000-0000-4000-8000-000000000003'),
 ('f0000000-0000-4000-8000-000000000006', 'b0000000-0000-4000-8000-000000000004', 'a0000000-0000-4000-8000-000000000004'),
 ('f0000000-0000-4000-8000-000000000007', 'b0000000-0000-4000-8000-000000000004', 'a0000000-0000-4000-8000-000000000008'),
 ('f0000000-0000-4000-8000-000000000008', 'b0000000-0000-4000-8000-000000000005', 'a0000000-0000-4000-8000-000000000001'),
 ('f0000000-0000-4000-8000-000000000009', 'b0000000-0000-4000-8000-000000000005', 'a0000000-0000-4000-8000-000000000005'),
 ('f0000000-0000-4000-8000-000000000010', 'b0000000-0000-4000-8000-000000000005', 'a0000000-0000-4000-8000-000000000006'),
 ('f0000000-0000-4000-8000-000000000011', 'b0000000-0000-4000-8000-000000000006', 'a0000000-0000-4000-8000-000000000009');

INSERT INTO schedules (id, professional_id, day_of_week, start_time, end_time, active, blocked)
SELECT ('e0000000-0000-4000-8000-0000000000' || p.n || d.n)::uuid,
       ('b0000000-0000-4000-8000-00000000000' || p.n)::uuid,
       d.day,
       CASE WHEN p.n = '5' THEN '10:00'::time ELSE '08:00'::time END,
       CASE WHEN p.n = '5' THEN '19:00'::time ELSE '18:00'::time END,
       true,
       (p.n = '3' AND d.day = 'SATURDAY')
FROM (VALUES ('1'), ('2'), ('3'), ('4'), ('5')) AS p(n)
CROSS JOIN (VALUES ('1','MONDAY'), ('2','TUESDAY'), ('3','WEDNESDAY'),
                   ('4','THURSDAY'), ('5','FRIDAY'), ('6','SATURDAY')) AS d(n, day)
WHERE NOT (p.n = '5' AND d.day = 'MONDAY');

INSERT INTO clients (id, name, cellphone_number, email) VALUES
 ('c0000000-0000-4000-8000-000000000001', 'Ana Souza',        '31980000001', 'ana.souza@salao.test'),
 ('c0000000-0000-4000-8000-000000000002', 'Beatriz Oliveira', '31980000002', 'beatriz.oliveira@salao.test'),
 ('c0000000-0000-4000-8000-000000000003', 'Carla Mendes',     '31980000003', 'carla.mendes@salao.test'),
 ('c0000000-0000-4000-8000-000000000004', 'Daniela Martins',  '31980000004', 'daniela.martins@salao.test'),
 ('c0000000-0000-4000-8000-000000000005', 'Eduarda Ribeiro',  '31980000005', 'eduarda.ribeiro@salao.test'),
 ('c0000000-0000-4000-8000-000000000006', 'Fabiana Teixeira', '31980000006', 'fabiana.teixeira@salao.test'),
 ('c0000000-0000-4000-8000-000000000007', 'Gabriela Nunes',   '31980000007', 'gabriela.nunes@salao.test'),
 ('c0000000-0000-4000-8000-000000000008', 'Helena Barbosa',   '31980000008', NULL);

CREATE TEMP TABLE tmp_appt (
    n int, client text, start_offset interval, status text, obs text, reminder boolean
) ON COMMIT DROP;

INSERT INTO tmp_appt VALUES
 ( 1, 'c0000000-0000-4000-8000-000000000001', interval '2 days 9 hours',    'SCHEDULED',            'Corte e escova para evento',            false),
 ( 2, 'c0000000-0000-4000-8000-000000000002', interval '2 days 14 hours',   'SCHEDULED',            NULL,                                    false),
 ( 3, 'c0000000-0000-4000-8000-000000000003', interval '3 days 10 hours',   'SCHEDULED',            'Pele sensível',                         false),
 ( 4, 'c0000000-0000-4000-8000-000000000004', interval '1 day 9 hours',     'CONFIRMED',            NULL,                                    false),
 ( 5, 'c0000000-0000-4000-8000-000000000005', interval '1 day 15 hours',    'PENDING_CONFIRMATION', 'Lembrete enviado, aguardando resposta', true),
 ( 6, 'c0000000-0000-4000-8000-000000000006', interval '2 days 16 hours',   'PENDING_CONFIRMATION', 'Lembrete enviado, aguardando resposta', true),
 ( 7, 'c0000000-0000-4000-8000-000000000007', interval '6 days 11 hours',   'SCHEDULED',            'Primeira vez no salão',                 false),
 ( 8, 'c0000000-0000-4000-8000-000000000008', interval '5 days 13 hours',   'SCHEDULED',            NULL,                                    false),
 ( 9, 'c0000000-0000-4000-8000-000000000003', interval '2 days 16 hours',   'DENIED',               'Cancelado pela cliente',                false),
 (10, 'c0000000-0000-4000-8000-000000000002', interval '4 days 10 hours',   'RESCHEDULED',          'Remarcado para outra data',             false),
 (11, 'c0000000-0000-4000-8000-000000000001', interval '-2 days 10 hours',  'CONCLUDED',            NULL,                                    false),
 (12, 'c0000000-0000-4000-8000-000000000002', interval '-5 days 15 hours',  'CONCLUDED',            NULL,                                    false),
 (13, 'c0000000-0000-4000-8000-000000000003', interval '-9 days 9 hours',   'CONCLUDED',            NULL,                                    false),
 (14, 'c0000000-0000-4000-8000-000000000004', interval '-12 days 11 hours', 'CONCLUDED',            NULL,                                    false),
 (15, 'c0000000-0000-4000-8000-000000000005', interval '-20 days 10 hours', 'CONCLUDED',            'Retoque de raiz',                       false),
 (16, 'c0000000-0000-4000-8000-000000000006', interval '-30 days 14 hours', 'CONCLUDED',            NULL,                                    false),
 (17, 'c0000000-0000-4000-8000-000000000007', interval '-45 days 16 hours', 'CONCLUDED',            'Sem avaliação',                         false);

CREATE TEMP TABLE tmp_item (
    appt int, service text, professional text, offset_min int
) ON COMMIT DROP;

INSERT INTO tmp_item VALUES
 ( 1, 'a0000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000001',  0),
 ( 1, 'a0000000-0000-4000-8000-000000000005', 'b0000000-0000-4000-8000-000000000001', 60),
 ( 2, 'a0000000-0000-4000-8000-000000000002', 'b0000000-0000-4000-8000-000000000002',  0),
 ( 3, 'a0000000-0000-4000-8000-000000000003', 'b0000000-0000-4000-8000-000000000003',  0),
 ( 4, 'a0000000-0000-4000-8000-000000000004', 'b0000000-0000-4000-8000-000000000004',  0),
 ( 4, 'a0000000-0000-4000-8000-000000000008', 'b0000000-0000-4000-8000-000000000004', 30),
 ( 5, 'a0000000-0000-4000-8000-000000000006', 'b0000000-0000-4000-8000-000000000005',  0),
 ( 6, 'a0000000-0000-4000-8000-000000000007', 'b0000000-0000-4000-8000-000000000002',  0),
 ( 7, 'a0000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000005',  0),
 ( 7, 'a0000000-0000-4000-8000-000000000006', 'b0000000-0000-4000-8000-000000000005', 60),
 ( 8, 'a0000000-0000-4000-8000-000000000002', 'b0000000-0000-4000-8000-000000000002',  0),
 ( 8, 'a0000000-0000-4000-8000-000000000004', 'b0000000-0000-4000-8000-000000000004', 60),
 ( 9, 'a0000000-0000-4000-8000-000000000002', 'b0000000-0000-4000-8000-000000000002',  0),
 (10, 'a0000000-0000-4000-8000-000000000005', 'b0000000-0000-4000-8000-000000000001',  0),
 (11, 'a0000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000001',  0),
 (11, 'a0000000-0000-4000-8000-000000000005', 'b0000000-0000-4000-8000-000000000001', 60),
 (12, 'a0000000-0000-4000-8000-000000000002', 'b0000000-0000-4000-8000-000000000002',  0),
 (13, 'a0000000-0000-4000-8000-000000000003', 'b0000000-0000-4000-8000-000000000003',  0),
 (14, 'a0000000-0000-4000-8000-000000000004', 'b0000000-0000-4000-8000-000000000004',  0),
 (14, 'a0000000-0000-4000-8000-000000000008', 'b0000000-0000-4000-8000-000000000004', 30),
 (15, 'a0000000-0000-4000-8000-000000000006', 'b0000000-0000-4000-8000-000000000005',  0),
 (16, 'a0000000-0000-4000-8000-000000000007', 'b0000000-0000-4000-8000-000000000002',  0),
 (17, 'a0000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000005',  0);

WITH t AS (
    SELECT now() AT TIME ZONE 'America/Sao_Paulo' AS local_now,
           date_trunc('day', now() AT TIME ZONE 'America/Sao_Paulo') AS d0
)
INSERT INTO appointments (id, reservation_code, client_id, general_observation, status,
                          created_at, last_update_at, reminder_sent_at)
SELECT ('d0000000-0000-4000-8000-0000000000' || lpad(a.n::text, 2, '0'))::uuid,
       'AGD-SEED' || lpad(a.n::text, 2, '0'),
       a.client::uuid,
       a.obs,
       a.status,
       LEAST(t.local_now, t.d0 + a.start_offset) - interval '3 days',
       CASE WHEN a.status = 'SCHEDULED' THEN LEAST(t.local_now, t.d0 + a.start_offset) - interval '3 days'
            ELSE LEAST(t.local_now, t.d0 + a.start_offset) END,
       CASE WHEN a.reminder THEN t.local_now - interval '1 hour' END
FROM tmp_appt a CROSS JOIN t;

WITH t AS (
    SELECT date_trunc('day', now() AT TIME ZONE 'America/Sao_Paulo') AS d0
)
INSERT INTO appointment_items (id, appointment_id, service_id, professional_id,
                               start_date_time, end_date_time, planned_duration,
                               applied_price, status, observation)
SELECT gen_random_uuid(),
       ('d0000000-0000-4000-8000-0000000000' || lpad(i.appt::text, 2, '0'))::uuid,
       s.id, i.professional::uuid,
       t.d0 + a.start_offset + make_interval(mins => i.offset_min),
       t.d0 + a.start_offset + make_interval(mins => i.offset_min + s.duration),
       s.duration, s.price,
       CASE a.status WHEN 'CONFIRMED'   THEN 'CONFIRMED'
                     WHEN 'CONCLUDED'   THEN 'CONCLUDED'
                     WHEN 'DENIED'      THEN 'CANCELED'
                     WHEN 'RESCHEDULED' THEN 'CANCELED'
                     ELSE 'SCHEDULED' END,
       NULL
FROM tmp_item i
JOIN tmp_appt a ON a.n = i.appt
JOIN services s ON s.id = i.service::uuid
CROSS JOIN t;

INSERT INTO appointment_history (id, appointment_id, type, previous_status, new_status,
                                 previous_date, previous_time, new_date, new_time, descricao, changed_at)
SELECT gen_random_uuid(), a.id, 'CREATED', NULL, 'SCHEDULED',
       NULL, NULL, f.first_start::date, f.first_start::time, 'Agendamento criado', a.created_at
FROM appointments a
JOIN (SELECT appointment_id, min(start_date_time) AS first_start
      FROM appointment_items GROUP BY appointment_id) f ON f.appointment_id = a.id
WHERE a.id::text LIKE 'd0000000-%';

INSERT INTO appointment_history (id, appointment_id, type, previous_status, new_status,
                                 previous_date, previous_time, new_date, new_time, descricao, changed_at)
SELECT gen_random_uuid(), a.id, 'STATUS_CHANGED', 'SCHEDULED', a.status,
       NULL, NULL, NULL, NULL, 'Status do agendamento alterado', a.last_update_at
FROM appointments a
WHERE a.id::text LIKE 'd0000000-%' AND a.status <> 'SCHEDULED';

INSERT INTO appointment_history (id, appointment_id, type, previous_status, new_status,
                                 previous_date, previous_time, new_date, new_time, descricao, changed_at)
SELECT gen_random_uuid(), a.id, 'RESCHEDULED', 'SCHEDULED', 'RESCHEDULED',
       f.first_start::date - 2, f.first_start::time, f.first_start::date, f.first_start::time,
       'Agendamento remarcado', a.last_update_at
FROM appointments a
JOIN (SELECT appointment_id, min(start_date_time) AS first_start
      FROM appointment_items GROUP BY appointment_id) f ON f.appointment_id = a.id
WHERE a.id = 'd0000000-0000-4000-8000-000000000010';

INSERT INTO appointment_history (id, appointment_id, type, previous_status, new_status,
                                 previous_date, previous_time, new_date, new_time, descricao, changed_at)
SELECT gen_random_uuid(), a.id, 'NOTES_UPDATED', NULL, NULL,
       NULL, NULL, NULL, NULL, 'Observações do agendamento atualizadas', a.created_at + interval '1 day'
FROM appointments a WHERE a.id = 'd0000000-0000-4000-8000-000000000001';

INSERT INTO reviews (id, appointment_id, nota, comentario, data_postagem)
SELECT gen_random_uuid(), v.appt::uuid, v.nota, v.txt,
       (SELECT min(start_date_time)::date + 1 FROM appointment_items WHERE appointment_id = v.appt::uuid)
FROM (VALUES
  ('d0000000-0000-4000-8000-000000000011', 5, 'Amei o corte e a escova, atendimento impecável!'),
  ('d0000000-0000-4000-8000-000000000012', 4, 'Unhas lindas, só atrasou um pouquinho.'),
  ('d0000000-0000-4000-8000-000000000013', 5, 'Pele renovada, super recomendo.'),
  ('d0000000-0000-4000-8000-000000000014', 5, 'Sobrancelha perfeita, voltarei com certeza.'),
  ('d0000000-0000-4000-8000-000000000015', 3, 'Gostei da cor, mas demorou mais que o previsto.'),
  ('d0000000-0000-4000-8000-000000000016', 4, 'Alongamento ficou ótimo, durou bastante.')
) AS v(appt, nota, txt);

INSERT INTO questions (id, client_id, pergunta, resposta, status, data_envio, data_resposta) VALUES
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000001', 'Vocês atendem aos domingos?',                      'Não, atendemos de segunda a sábado, das 8h às 18h.', 'ANSWERED', current_date - 5, current_date - 4),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000002', 'Aceitam cartão de crédito?',                       'Sim, aceitamos crédito, débito e Pix.',              'ANSWERED', current_date - 3, current_date - 3),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000003', 'A limpeza de pele é indicada para pele sensível?', NULL,                                                 'PENDING',  current_date - 1, NULL),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000004', 'Quanto tempo dura a henna na sobrancelha?',        'Em média de 7 a 15 dias.',                           'ANSWERED', current_date - 8, current_date - 7),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000005', 'Posso remarcar meu horário pelo site?',            NULL,                                                 'PENDING',  current_date,     NULL),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000006', 'Preciso levar algum produto para a coloração?',    NULL,                                                 'PENDING',  current_date - 2, NULL),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000007', 'Tem estacionamento no local?',                     'Sim, temos vagas gratuitas em frente ao salão.',     'ANSWERED', current_date - 10, current_date - 9);

INSERT INTO emails (id, user_id, email_from, email_to, subject, text, html, send_email_date, status_email) VALUES
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000005', 'salao@salao.test', 'eduarda.ribeiro@salao.test', 'Confirme seu agendamento AGD-SEED05', 'Lembrete de agendamento.', '<p>Lembrete de agendamento.</p>', now() - interval '1 hour',  'SENT'),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000006', 'salao@salao.test', 'fabiana.teixeira@salao.test', 'Confirme seu agendamento AGD-SEED06', 'Lembrete de agendamento.', '<p>Lembrete de agendamento.</p>', now() - interval '1 hour',  'SENT'),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000008', 'salao@salao.test', 'helena.barbosa@salao.test',   'Confirme seu agendamento AGD-SEED08', 'Lembrete de agendamento.', '<p>Lembrete de agendamento.</p>', now() - interval '2 days', 'ERROR');

COMMIT;

SELECT a.reservation_code, a.status, c.name AS cliente,
       min(i.start_date_time) AS inicio, count(i.id) AS servicos, sum(i.applied_price) AS total
FROM appointments a
JOIN clients c ON c.id = a.client_id
JOIN appointment_items i ON i.appointment_id = a.id
WHERE a.id::text LIKE 'd0000000-%'
GROUP BY a.reservation_code, a.status, c.name
ORDER BY inicio DESC;
