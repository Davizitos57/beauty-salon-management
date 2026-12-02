-- Adiciona o status PENDING_CONFIRMATION às constraints de status.
--
-- Com ddl-auto=update, o Hibernate 6 cria um CHECK com os valores do enum
-- (@Enumerated(STRING)) mas não o atualiza quando o enum ganha um valor novo.
-- Sem este script, salvar um agendamento em PENDING_CONFIRMATION falha.
--
-- Idempotente: pode ser executado mais de uma vez.
-- Uso: docker exec -i salao-postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"' < backend/scripts/migrations/2026-11-26-pending-confirmation-status.sql

BEGIN;

ALTER TABLE appointments DROP CONSTRAINT IF EXISTS appointments_status_check;
ALTER TABLE appointments ADD CONSTRAINT appointments_status_check
    CHECK (status IN ('SCHEDULED', 'PENDING_CONFIRMATION', 'CONFIRMED', 'CONCLUDED', 'DENIED', 'RESCHEDULED'));

ALTER TABLE appointment_history DROP CONSTRAINT IF EXISTS appointment_history_previous_status_check;
ALTER TABLE appointment_history ADD CONSTRAINT appointment_history_previous_status_check
    CHECK (previous_status IN ('SCHEDULED', 'PENDING_CONFIRMATION', 'CONFIRMED', 'CONCLUDED', 'DENIED', 'RESCHEDULED'));

ALTER TABLE appointment_history DROP CONSTRAINT IF EXISTS appointment_history_new_status_check;
ALTER TABLE appointment_history ADD CONSTRAINT appointment_history_new_status_check
    CHECK (new_status IN ('SCHEDULED', 'PENDING_CONFIRMATION', 'CONFIRMED', 'CONCLUDED', 'DENIED', 'RESCHEDULED'));

COMMIT;
