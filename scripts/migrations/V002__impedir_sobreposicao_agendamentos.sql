BEGIN;

-- Permite comparar UUID e intervalos utilizando GiST.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Bloqueia alterações concorrentes durante a migração.
LOCK TABLE public.appointment_items IN ACCESS EXCLUSIVE MODE;

DO $$
BEGIN
    -- Impede a migração se houver intervalos inválidos.
    IF EXISTS (
        SELECT 1
        FROM public.appointment_items
        WHERE start_date_time >= end_date_time
    ) THEN
        RAISE EXCEPTION
            'Migracao interrompida: existem intervalos invalidos';
    END IF;

    -- Verifica conflitos existentes entre serviços ativos.
    IF EXISTS (
        SELECT 1
        FROM public.appointment_items a
        JOIN public.appointment_items b
          ON a.professional_id = b.professional_id
         AND a.id < b.id
         AND a.start_date_time < b.end_date_time
         AND a.end_date_time > b.start_date_time
        WHERE a.status <> 'CANCELED'
          AND b.status <> 'CANCELED'
    ) THEN
        RAISE EXCEPTION
            'Migracao interrompida: existem horarios sobrepostos';
    END IF;

    -- Permite reexecutar a migração sem duplicar a restrição.
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conrelid = 'public.appointment_items'::regclass
          AND conname = 'appointment_items_no_overlap'
    ) THEN

        ALTER TABLE public.appointment_items
        ADD CONSTRAINT appointment_items_no_overlap
        EXCLUDE USING gist (
            professional_id WITH =,
            tsrange(
                start_date_time,
                end_date_time,
                '[)'
            ) WITH &&
        )
        WHERE (status <> 'CANCELED')
        DEFERRABLE INITIALLY DEFERRED;

        RAISE NOTICE 'Protecao contra sobreposicao criada';
    ELSE
        RAISE NOTICE 'Protecao ja existente';
    END IF;
END;
$$;

COMMIT;
