BEGIN;
ALTER TABLE public.system_messages ADD COLUMN IF NOT EXISTS social_event_key text,
    ADD COLUMN IF NOT EXISTS social_product_id uuid, ADD COLUMN IF NOT EXISTS social_comment_id uuid;
CREATE UNIQUE INDEX IF NOT EXISTS system_messages_social_event_once
    ON public.system_messages(recipient_id, social_event_key) WHERE social_event_key IS NOT NULL;
COMMIT;
