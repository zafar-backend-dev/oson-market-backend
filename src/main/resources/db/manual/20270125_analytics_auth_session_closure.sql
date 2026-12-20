BEGIN;

CREATE OR REPLACE FUNCTION
    public.analytics_close_revoked_auth_session()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = pg_catalog, public
AS $function$
BEGIN

    IF OLD.revoked_at IS NULL
       AND NEW.revoked_at IS NOT NULL THEN

        BEGIN

            UPDATE public.analytics_sessions AS a
            SET ended_at = GREATEST(
                a.started_at,
                a.last_activity_at,
                NEW.revoked_at
            )
            FROM public.analytics_subjects AS s
            WHERE a.auth_session_id = NEW.id
              AND a.subject_id = s.id
              AND s.user_id = NEW.user_id
              AND a.ended_at IS NULL;

        EXCEPTION WHEN OTHERS THEN

            RAISE WARNING
                'Analytics session closure failed. SQLSTATE: %',
                SQLSTATE;

        END;

    END IF;

    RETURN NEW;

END;
$function$;

DROP TRIGGER IF EXISTS
    trg_analytics_auth_session_revoked
ON public.refresh_tokens;

CREATE TRIGGER trg_analytics_auth_session_revoked
AFTER UPDATE OF revoked_at
ON public.refresh_tokens
FOR EACH ROW
WHEN (
    OLD.revoked_at IS NULL
    AND NEW.revoked_at IS NOT NULL
)
EXECUTE FUNCTION
    public.analytics_close_revoked_auth_session();

COMMIT;