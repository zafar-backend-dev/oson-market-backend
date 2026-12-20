CREATE TABLE IF NOT EXISTS public.user_presence_sessions (
    user_id UUID NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    session_id UUID NOT NULL,
    client_id UUID NOT NULL,
    channel VARCHAR(8) NOT NULL CHECK (channel IN ('WEB', 'APP')),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (user_id, session_id, client_id)
);

CREATE INDEX IF NOT EXISTS idx_presence_active
    ON public.user_presence_sessions(user_id, active, last_seen_at DESC);

CREATE TABLE IF NOT EXISTS public.user_presence_history (
    user_id UUID PRIMARY KEY REFERENCES public.users(id) ON DELETE CASCADE,
    last_seen_at TIMESTAMPTZ NOT NULL
);