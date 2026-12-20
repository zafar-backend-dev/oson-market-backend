BEGIN;

CREATE OR REPLACE FUNCTION
    public.analytics_reconcile_closed_sessions(
        p_batch_size INTEGER DEFAULT 500
    )
RETURNS INTEGER
LANGUAGE plpgsql
SET search_path = pg_catalog, public
AS $function$
DECLARE
    v_updated INTEGER;
    v_now TIMESTAMPTZ := clock_timestamp();
BEGIN

    IF p_batch_size IS NULL
       OR p_batch_size < 1
       OR p_batch_size > 5000 THEN

        RAISE EXCEPTION
            'Invalid analytics reconciliation batch size';

    END IF;

    WITH candidates AS (

        SELECT
            a.id,

            GREATEST(
                a.started_at,
                a.last_activity_at,

                CASE

                    WHEN r.id IS NULL
                    THEN a.last_activity_at

                    ELSE LEAST(
                        COALESCE(r.revoked_at, v_now),
                        r.expires_at,
                        v_now
                    )

                END

            ) AS closure_time

        FROM public.analytics_sessions a

        JOIN public.analytics_subjects s
          ON s.id = a.subject_id

        LEFT JOIN public.refresh_tokens r
          ON r.id = a.auth_session_id
         AND r.user_id = s.user_id

        WHERE a.ended_at IS NULL
          AND a.auth_session_id IS NOT NULL

          AND (
              r.id IS NULL
              OR r.revoked_at IS NOT NULL
              OR r.expires_at <= v_now
          )

        ORDER BY a.started_at, a.id

        LIMIT p_batch_size

        FOR UPDATE OF a SKIP LOCKED

    )

    UPDATE public.analytics_sessions a

    SET ended_at = c.closure_time

    FROM candidates c

    WHERE a.id = c.id
      AND a.ended_at IS NULL;

    GET DIAGNOSTICS v_updated = ROW_COUNT;

    RETURN v_updated;

END;
$function$;

REVOKE ALL ON FUNCTION
    public.analytics_reconcile_closed_sessions(INTEGER)
FROM PUBLIC;

CREATE INDEX IF NOT EXISTS
    idx_analytics_sessions_open_reconciliation
ON public.analytics_sessions (
    started_at,
    id
)
WHERE ended_at IS NULL
  AND auth_session_id IS NOT NULL;

COMMIT;