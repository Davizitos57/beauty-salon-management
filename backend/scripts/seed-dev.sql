-- =====================================================================
-- Carga de dados para testes locais (desenvolvimento).
--
-- Pode ser executado várias vezes: remove os registros da carga anterior
-- e recria tudo com horários RELATIVOS ao momento da execução, para que
-- o AppointmentReminderJob encontre agendamentos na janela (agora+12h, agora+24h].
--
-- Uso:
--   PGPASSWORD=secret psql -h localhost -p 5433 -U myuser -d beauty_salon_db -f backend/scripts/seed-dev.sql
--
-- Pré-requisito em bancos criados antes de 26/11/2026: aplicar
--   backend/scripts/migrations/2026-11-26-pending-confirmation-status.sql
--
-- IDs fixos por tabela (prefixo):  a = services, b = professionales,
-- c = clients, d = appointments, e = schedules, f = professional_service
-- =====================================================================

BEGIN;

-- ---------------------------------------------------------------- limpeza
DELETE FROM reviews             WHERE appointment_id::text LIKE 'd0000000-%';
DELETE FROM appointment_history WHERE appointment_id::text LIKE 'd0000000-%';
DELETE FROM appointments        WHERE id::text LIKE 'd0000000-%';
DELETE FROM questions           WHERE client_id::text LIKE 'c0000000-%';
DELETE FROM schedules           WHERE id::text LIKE 'e0000000-%';
DELETE FROM professional_service WHERE id::text LIKE 'f0000000-%';
DELETE FROM clients             WHERE id::text LIKE 'c0000000-%';
DELETE FROM professionales      WHERE id::text LIKE 'b0000000-%';
DELETE FROM services            WHERE id::text LIKE 'a0000000-%';

-- --------------------------------------------------------------- serviços
INSERT INTO services (id, name, description, observations, price, duration, category, is_popular, active) VALUES
 ('a0000000-0000-4000-8000-000000000001', 'Corte feminino',       'Corte com lavagem e finalização',            'Chegar com o cabelo seco', 90.00, 60, 'HAIR',      true,  true),
 ('a0000000-0000-4000-8000-000000000002', 'Manicure e pedicure',  'Cutilagem, esmaltação e hidratação',         NULL,                        70.00, 45, 'NAILS',     true,  true),
 ('a0000000-0000-4000-8000-000000000003', 'Limpeza de pele',      'Limpeza profunda com extração e máscara',    'Evitar sol 24h antes',      150.00, 90, 'AESTHETIC', false, true),
 ('a0000000-0000-4000-8000-000000000004', 'Design de sobrancelha','Design com pinça e henna opcional',          NULL,                        45.00, 30, 'EYEBROW',   true,  true),
 ('a0000000-0000-4000-8000-000000000005', 'Escova modeladora',    'Escova com finalização e proteção térmica',  NULL,                        60.00, 40, 'HAIR',      false, true);

-- ---------------------------------------------------------- profissionais
INSERT INTO professionales (id, name, email, password, cellphone_number, active, created_at) VALUES
 ('b0000000-0000-4000-8000-000000000001', 'Elisete Fernandes', 'elisete@salao.test',  'dev-only', '31990000001', true, now()),
 ('b0000000-0000-4000-8000-000000000002', 'Juliana Costa',     'juliana@salao.test',  'dev-only', '31990000002', true, now()),
 ('b0000000-0000-4000-8000-000000000003', 'Patrícia Lima',     'patricia@salao.test', 'dev-only', '31990000003', true, now()),
 ('b0000000-0000-4000-8000-000000000004', 'Renata Alves',      'renata@salao.test',   'dev-only', '31990000004', true, now()),
 ('b0000000-0000-4000-8000-000000000005', 'Camila Rocha',      'camila@salao.test',   'dev-only', '31990000005', true, now());

-- ------------------------------------------- serviço x profissional (1:1)
INSERT INTO professional_service (id, professional_id, service_id) VALUES
 ('f0000000-0000-4000-8000-000000000001', 'b0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000001'),
 ('f0000000-0000-4000-8000-000000000002', 'b0000000-0000-4000-8000-000000000002', 'a0000000-0000-4000-8000-000000000002'),
 ('f0000000-0000-4000-8000-000000000003', 'b0000000-0000-4000-8000-000000000003', 'a0000000-0000-4000-8000-000000000003'),
 ('f0000000-0000-4000-8000-000000000004', 'b0000000-0000-4000-8000-000000000004', 'a0000000-0000-4000-8000-000000000004'),
 ('f0000000-0000-4000-8000-000000000005', 'b0000000-0000-4000-8000-000000000005', 'a0000000-0000-4000-8000-000000000005');

-- ---------------------- horários de trabalho: seg-sáb, 08:00-18:00, por profissional
INSERT INTO schedules (id, professional_id, day_of_week, start_time, end_time, active, blocked)
SELECT ('e0000000-0000-4000-8000-0000000000' || p.n || d.n)::uuid,
       ('b0000000-0000-4000-8000-00000000000' || p.n)::uuid,
       d.day, '08:00', '18:00', true, false
FROM (VALUES ('1'), ('2'), ('3'), ('4'), ('5')) AS p(n)
CROSS JOIN (VALUES ('1','MONDAY'), ('2','TUESDAY'), ('3','WEDNESDAY'),
                   ('4','THURSDAY'), ('5','FRIDAY'), ('6','SATURDAY')) AS d(n, day);

-- ---------------------------------------------------------------- clientes
INSERT INTO clients (id, name, cellphone_number, email) VALUES
 ('c0000000-0000-4000-8000-000000000001', 'Ana Souza',        '31980000001', 'bmariaclara831@gmail.com'),
 ('c0000000-0000-4000-8000-000000000002', 'Beatriz Oliveira', '31980000002', 'bmariaclara831@gmail.com'),
 ('c0000000-0000-4000-8000-000000000003', 'Carla Mendes',     '31980000003', 'bmariaclara831@gmail.com'),
 ('c0000000-0000-4000-8000-000000000004', 'Daniela Martins',  '31980000004', 'bmariaclara831@gmail.com'),
 ('c0000000-0000-4000-8000-000000000005', 'Eduarda Ribeiro',  '31980000005', 'bmariaclara831@gmail.com');

-- ------------------------------------------------------------ agendamentos
-- d...01-05: futuros (teste do lembrete)   d...06-10: concluídos (para avaliações)
INSERT INTO appointments (id, reservation_code, client_id, service_id, professional_id,
                          date, start_date_time, end_date_time, status, general_observation,
                          created_at, last_update_at, reminder_sent_at)
SELECT v.id::uuid, v.code, v.client::uuid, v.service::uuid, ps.professional_id,
       (t.base + v.offset_)::date,
       (t.base + v.offset_)::time,
       (t.base + v.offset_ + make_interval(mins => s.duration))::time,
       v.status, v.obs,
       t.local_now - interval '2 days', t.local_now, NULL
FROM (VALUES
   -- dentro da janela do lembrete -> DEVEM receber o e-mail
   ('d0000000-0000-4000-8000-000000000001', 'AGD-SEED01', 'c0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000001', interval '14 hours', 'SCHEDULED', 'Lembrete: dentro da janela (~14h)'),
   ('d0000000-0000-4000-8000-000000000002', 'AGD-SEED02', 'c0000000-0000-4000-8000-000000000002', 'a0000000-0000-4000-8000-000000000002', interval '18 hours', 'SCHEDULED', 'Lembrete: dentro da janela (~18h)'),
   ('d0000000-0000-4000-8000-000000000003', 'AGD-SEED03', 'c0000000-0000-4000-8000-000000000003', 'a0000000-0000-4000-8000-000000000003', interval '23 hours', 'SCHEDULED', 'Lembrete: dentro da janela (~23h)'),
   -- controles -> NÃO devem receber o e-mail
   ('d0000000-0000-4000-8000-000000000004', 'AGD-SEED04', 'c0000000-0000-4000-8000-000000000004', 'a0000000-0000-4000-8000-000000000004', interval '20 hours', 'CONFIRMED', 'Controle: já confirmado'),
   ('d0000000-0000-4000-8000-000000000005', 'AGD-SEED05', 'c0000000-0000-4000-8000-000000000005', 'a0000000-0000-4000-8000-000000000005', interval '3 days',   'SCHEDULED', 'Controle: fora da janela (+3 dias)'),
   ('d0000000-0000-4000-8000-000000000011', 'AGD-SEED11', 'c0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000002', interval '16 hours', 'PENDING_CONFIRMATION', 'Controle: lembrete já enviado, aguardando resposta'),
   -- histórico
   ('d0000000-0000-4000-8000-000000000006', 'AGD-SEED06', 'c0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000001', interval '-7 days',  'CONCLUDED', NULL),
   ('d0000000-0000-4000-8000-000000000007', 'AGD-SEED07', 'c0000000-0000-4000-8000-000000000002', 'a0000000-0000-4000-8000-000000000002', interval '-10 days', 'CONCLUDED', NULL),
   ('d0000000-0000-4000-8000-000000000008', 'AGD-SEED08', 'c0000000-0000-4000-8000-000000000003', 'a0000000-0000-4000-8000-000000000003', interval '-14 days', 'CONCLUDED', NULL),
   ('d0000000-0000-4000-8000-000000000009', 'AGD-SEED09', 'c0000000-0000-4000-8000-000000000004', 'a0000000-0000-4000-8000-000000000004', interval '-21 days', 'CONCLUDED', NULL),
   ('d0000000-0000-4000-8000-000000000010', 'AGD-SEED10', 'c0000000-0000-4000-8000-000000000005', 'a0000000-0000-4000-8000-000000000005', interval '-30 days', 'CONCLUDED', NULL)
) AS v(id, code, client, service, offset_, status, obs)
CROSS JOIN (SELECT date_trunc('hour', now() AT TIME ZONE 'America/Sao_Paulo') AS base,
                   now() AT TIME ZONE 'America/Sao_Paulo'                     AS local_now) AS t
JOIN services s              ON s.id = v.service::uuid
JOIN professional_service ps ON ps.service_id = s.id;

-- quem já está aguardando confirmação recebeu o lembrete
UPDATE appointments SET reminder_sent_at = last_update_at
WHERE id::text LIKE 'd0000000-%' AND status = 'PENDING_CONFIRMATION';

-- ------------------------------------------------- histórico de agendamentos
INSERT INTO appointment_history (id, appointment_id, type, previous_status, new_status,
                                 previous_date, previous_time, new_date, new_time, descricao, changed_at)
SELECT gen_random_uuid(), a.id, 'CREATED', NULL, 'SCHEDULED',
       NULL, NULL, a.date, a.start_date_time, 'Agendamento criado', a.created_at
FROM appointments a WHERE a.id::text LIKE 'd0000000-%';

INSERT INTO appointment_history (id, appointment_id, type, previous_status, new_status,
                                 previous_date, previous_time, new_date, new_time, descricao, changed_at)
SELECT gen_random_uuid(), a.id, 'STATUS_CHANGED', 'SCHEDULED', a.status,
       NULL, NULL, NULL, NULL, 'Status do agendamento alterado', a.last_update_at
FROM appointments a WHERE a.id::text LIKE 'd0000000-%' AND a.status <> 'SCHEDULED';

-- --------------------------------------------------------------- avaliações
INSERT INTO reviews (id, appointment_id, nota, comentario, data_postagem)
SELECT gen_random_uuid(), v.appt::uuid, v.nota, v.txt, a.date + 1
FROM (VALUES
  ('d0000000-0000-4000-8000-000000000006', 5, 'Amei o corte, atendimento impecável!'),
  ('d0000000-0000-4000-8000-000000000007', 4, 'Unhas lindas, só atrasou um pouquinho.'),
  ('d0000000-0000-4000-8000-000000000008', 5, 'Pele renovada, super recomendo.'),
  ('d0000000-0000-4000-8000-000000000009', 5, 'Sobrancelha perfeita, voltarei com certeza.'),
  ('d0000000-0000-4000-8000-000000000010', 3, 'Gostei da escova, mas poderia durar mais.')
) AS v(appt, nota, txt)
JOIN appointments a ON a.id = v.appt::uuid;

-- --------------------------------------------------------------- dúvidas
INSERT INTO questions (id, client_id, pergunta, resposta, status, data_envio, data_resposta) VALUES
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000001', 'Vocês atendem aos domingos?',                    'Não, atendemos de segunda a sábado, das 8h às 18h.', 'ANSWERED', current_date - 5, current_date - 4),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000002', 'Aceitam cartão de crédito?',                     'Sim, aceitamos crédito, débito e Pix.',              'ANSWERED', current_date - 3, current_date - 3),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000003', 'A limpeza de pele é indicada para pele sensível?', NULL,                                                 'PENDING',  current_date - 1, NULL),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000004', 'Quanto tempo dura a henna na sobrancelha?',      'Em média de 7 a 15 dias.',                           'ANSWERED', current_date - 8, current_date - 7),
 (gen_random_uuid(), 'c0000000-0000-4000-8000-000000000005', 'Posso remarcar meu horário pelo site?',          NULL,                                                 'PENDING',  current_date,     NULL);

COMMIT;

-- Conferência rápida
SELECT a.reservation_code, a.status, c.email,
       (a.date + a.start_date_time) AS inicio,
       CASE WHEN a.status = 'SCHEDULED'
             AND (a.date + a.start_date_time) >  (now() AT TIME ZONE 'America/Sao_Paulo') + interval '12 hours'
             AND (a.date + a.start_date_time) <= (now() AT TIME ZONE 'America/Sao_Paulo') + interval '24 hours'
            THEN 'SIM' ELSE '-' END AS recebe_lembrete
FROM appointments a JOIN clients c ON c.id = a.client_id
WHERE a.id::text LIKE 'd0000000-%'
ORDER BY inicio DESC;
