BEGIN;

ALTER TABLE public.professionales
    ADD COLUMN IF NOT EXISTS admin boolean NOT NULL DEFAULT false;

ALTER TABLE public.professionales
    ADD COLUMN IF NOT EXISTS must_change_password boolean NOT NULL DEFAULT false;

-- Elisete e a administradora do salao.
UPDATE public.professionales
SET admin = true
WHERE lower(email) = 'elisete@salao.test';

-- O e-mail e o login, entao nao pode se repetir.
CREATE UNIQUE INDEX IF NOT EXISTS professionales_email_unico
    ON public.professionales (lower(email));

COMMIT;
