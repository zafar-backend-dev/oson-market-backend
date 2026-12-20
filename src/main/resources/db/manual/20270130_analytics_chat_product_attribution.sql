BEGIN;

ALTER TABLE public.analytics_server_events
    ADD COLUMN IF NOT EXISTS product_id UUID;

ALTER TABLE public.analytics_server_events
    ADD CONSTRAINT chk_analytics_server_product_context
    CHECK (
        product_id IS NULL
        OR (
            entity_type = 'CHAT_MESSAGE'
            AND event_type = 'CHAT_MESSAGE_SENT'
        )
    );

CREATE INDEX IF NOT EXISTS
    idx_analytics_server_chat_product
ON public.analytics_server_events (
    product_id,
    occurred_at DESC
)
WHERE product_id IS NOT NULL
  AND event_type = 'CHAT_MESSAGE_SENT';

COMMIT;