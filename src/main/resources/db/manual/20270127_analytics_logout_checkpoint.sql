BEGIN;

CREATE OR REPLACE FUNCTION
    public.analytics_save_logout_checkpoint(
        p_auth_session_id UUID,
        p_user_id UUID,
        p_session_id UUID,
        p_active BIGINT,
        p_idle BIGINT,
        p_background BIGINT,
        p_unknown BIGINT
    )
RETURNS BOOLEAN
LANGUAGE plpgsql
SET search_path = pg_catalog, public
AS $function$
DECLARE

    v_subject_id UUID;
    v_total NUMERIC;
    v_updated INTEGER;

BEGIN

    IF p_auth_session_id IS NULL
       OR p_user_id IS NULL
       OR p_session_id IS NULL
       OR p_active IS NULL
       OR p_idle IS NULL
       OR p_background IS NULL
       OR p_unknown IS NULL
       OR p_active < 0
       OR p_idle < 0
       OR p_background < 0
       OR p_unknown < 0 THEN

        RETURN FALSE;

    END IF;

    v_total :=
          p_active::NUMERIC
        + p_idle::NUMERIC
        + p_background::NUMERIC
        + p_unknown::NUMERIC;

    IF v_total <= 0
       OR v_total > 9223372036854775807 THEN

        RETURN FALSE;

    END IF;

    PERFORM r.id
    FROM public.refresh_tokens r
    WHERE r.id = p_auth_session_id
      AND r.user_id = p_user_id
      AND r.revoked_at IS NULL
      AND r.expires_at > clock_timestamp()
    FOR UPDATE OF r;

    IF NOT FOUND THEN
        RETURN FALSE;
    END IF;

    SELECT s.id
    INTO v_subject_id
    FROM public.analytics_subjects s
    WHERE s.user_id = p_user_id;

    IF v_subject_id IS NULL THEN
        RETURN FALSE;
    END IF;

    PERFORM c.subject_id
    FROM public.analytics_consents c
    WHERE c.subject_id = v_subject_id
      AND c.analytics_allowed = TRUE
      AND c.policy_version = 1
    FOR UPDATE OF c;

    IF NOT FOUND THEN
        RETURN FALSE;
    END IF;

    UPDATE public.analytics_sessions a

    SET active_duration_ms = p_active,
        idle_duration_ms = p_idle,
        background_duration_ms = p_background,
        unknown_duration_ms = p_unknown,
        last_activity_at = GREATEST(
            a.last_activity_at,
            clock_timestamp()
        )

    WHERE a.id = p_session_id
      AND a.subject_id = v_subject_id
      AND a.auth_session_id = p_auth_session_id
      AND a.ended_at IS NULL

      AND a.active_duration_ms <= p_active
      AND a.idle_duration_ms <= p_idle
      AND a.background_duration_ms <= p_background
      AND a.unknown_duration_ms <= p_unknown

      AND v_total <= GREATEST(
          0,
          EXTRACT(EPOCH FROM (
              clock_timestamp() - a.started_at
          )) * 1000
      );

    GET DIAGNOSTICS v_updated = ROW_COUNT;

    RETURN v_updated = 1;

END;
$function$;

REVOKE ALL ON FUNCTION
    public.analytics_save_logout_checkpoint(
        UUID,
        UUID,
        UUID,
        BIGINT,
        BIGINT,
        BIGINT,
        BIGINT
    )
FROM PUBLIC;

COMMIT;