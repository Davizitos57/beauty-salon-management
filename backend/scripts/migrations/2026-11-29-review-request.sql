BEGIN;

ALTER TABLE appointments ADD COLUMN IF NOT EXISTS review_request_sent_at timestamp;

ALTER TABLE reviews ALTER COLUMN comentario DROP NOT NULL;

COMMIT;
