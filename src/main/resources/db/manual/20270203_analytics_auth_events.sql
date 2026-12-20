BEGIN;

DO $migration$
DECLARE
    item RECORD;
    original_expression TEXT;
    extended_expression TEXT;
    modified_count INTEGER := 0;
BEGIN
    IF to_regclass('public.analytics_server_events') IS NULL THEN
        RAISE EXCEPTION
            'Analytics server event foundation is missing';
    END IF;

    FOR item IN
        SELECT
            c.conname,
            pg_get_expr(c.conbin, c.conrelid) AS expression
        FROM pg_constraint c
        WHERE c.conrelid =
            'public.analytics_server_events'::regclass
          AND c.contype = 'c'
          AND pg_get_expr(c.conbin, c.conrelid)
                LIKE '%entity_type%'
    LOOP
        original_expression := item.expression;

        extended_expression :=
            '(' || original_expression || ') OR ' ||
            '(entity_type = ''AUTH_LOGIN'' ' ||
            'AND event_type = ''LOGIN_SUCCEEDED'')';

        EXECUTE format(
            'ALTER TABLE public.analytics_server_events DROP CONSTRAINT %I',
            item.conname
        );

        EXECUTE format(
            'ALTER TABLE public.analytics_server_events ADD CONSTRAINT %I CHECK (%s)',
            item.conname,
            extended_expression
        );

        modified_count := modified_count + 1;
    END LOOP;

    IF modified_count = 0 THEN
        RAISE EXCEPTION
            'Expected server event constraints not found';
    END IF;
END;
$migration$;

ALTER TABLE public.analytics_server_events
    ADD CONSTRAINT ck_analytics_auth_login_mapping
    CHECK (
        (
            entity_type = 'AUTH_LOGIN'
            AND event_type = 'LOGIN_SUCCEEDED'
        )
        OR
        (
            entity_type <> 'AUTH_LOGIN'
            AND event_type <> 'LOGIN_SUCCEEDED'
        )
    );

COMMIT;