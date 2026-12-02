BEGIN;

-- Bloqueia alteracoes durante a migracao.
LOCK TABLE public.appointments IN ACCESS EXCLUSIVE MODE;

DO $$
DECLARE
    quantidade_colunas_antigas INTEGER;
    possui_dados_antigos BOOLEAN;
BEGIN
    -- Verifica quantas colunas antigas ainda existem.
    SELECT COUNT(*)
    INTO quantidade_colunas_antigas
    FROM information_schema.columns
    WHERE table_schema = 'public'
      AND table_name = 'appointments'
      AND column_name IN (
          'service_id',
          'professional_id',
          'date',
          'start_date_time',
          'end_date_time'
      );

    IF quantidade_colunas_antigas = 0 THEN
        RAISE NOTICE 'Migracao ja aplicada: colunas antigas ausentes';

    ELSIF quantidade_colunas_antigas <> 5 THEN
        RAISE EXCEPTION
            'Estrutura inesperada: apenas % das 5 colunas antigas existem',
            quantidade_colunas_antigas;

    ELSE
        -- SQL dinamico para consultar colunas que podem nao existir.
        EXECUTE '
            SELECT EXISTS (
                SELECT 1
                FROM public.appointments
                WHERE service_id IS NOT NULL
                   OR professional_id IS NOT NULL
                   OR date IS NOT NULL
                   OR start_date_time IS NOT NULL
                   OR end_date_time IS NOT NULL
            )
        '
        INTO possui_dados_antigos;

        IF possui_dados_antigos THEN
            RAISE EXCEPTION
                'Migracao interrompida: existem dados da modelagem antiga';
        END IF;

        -- Impede a remocao quando existem reservas sem itens.
        IF EXISTS (
            SELECT 1
            FROM public.appointments a
            WHERE NOT EXISTS (
                SELECT 1
                FROM public.appointment_items ai
                WHERE ai.appointment_id = a.id
            )
        ) THEN
            RAISE EXCEPTION
                'Migracao interrompida: existem agendamentos sem itens';
        END IF;

        -- Remove os campos da implementacao anterior.
        ALTER TABLE public.appointments
            DROP COLUMN service_id,
            DROP COLUMN professional_id,
            DROP COLUMN date,
            DROP COLUMN start_date_time,
            DROP COLUMN end_date_time;

        RAISE NOTICE 'Colunas antigas removidas com sucesso';
    END IF;
END;
$$;

COMMIT;
