BEGIN;

ALTER TABLE public.analytics_sessions
    ADD COLUMN IF NOT EXISTS auth_session_id UUID;

CREATE INDEX IF NOT EXISTS
    idx_analytics_sessions_auth_session
ON public.analytics_sessions (
    auth_session_id,
    subject_id
)
WHERE ended_at IS NULL
  AND auth_session_id IS NOT NULL;

COMMIT;