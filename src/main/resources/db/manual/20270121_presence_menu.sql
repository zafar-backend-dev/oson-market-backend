ALTER TABLE public.user_presence_sessions
    ADD COLUMN IF NOT EXISTS current_menu VARCHAR(32);

ALTER TABLE public.user_presence_history
    ADD COLUMN IF NOT EXISTS last_menu VARCHAR(32);

ALTER TABLE public.user_presence_history
    ADD COLUMN IF NOT EXISTS last_channel VARCHAR(8);

CREATE INDEX IF NOT EXISTS idx_presence_menu_active
    ON public.user_presence_sessions
    (user_id, last_seen_at DESC)
    WHERE active = TRUE;