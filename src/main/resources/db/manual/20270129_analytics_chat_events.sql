-- Stage 3.12.3.1
-- Manual migration. Do not apply automatically.
-- Requires 20270128_analytics_server_events.sql.

BEGIN;

ALTER TABLE public.analytics_server_events
    DROP CONSTRAINT chk_analytics_server_event_kind;

ALTER TABLE public.analytics_server_events
    ADD CONSTRAINT chk_analytics_server_event_kind
    CHECK (
        (
            entity_type = 'ORDER'
            AND event_type IN (
                'ORDER_CREATED',
                'ORDER_CANCELLED',
                'ORDER_COMPLETED'
            )
        )
        OR
        (
            entity_type = 'PAYMENT'
            AND event_type IN (
                'PAYMENT_SUCCEEDED',
                'PAYMENT_FAILED',
                'PAYMENT_CANCELLED'
            )
        )
        OR
        (
            entity_type = 'CHAT_MESSAGE'
            AND event_type IN (
                'CHAT_MESSAGE_SENT',
                'CHAT_MESSAGE_DELETED',
                'CHAT_VOICE_SENT',
                'CHAT_ATTACHMENT_SENT'
            )
        )
        OR
        (
            entity_type = 'CHAT_REACTION'
            AND event_type = 'CHAT_REACTION_ADDED'
        )
    );

COMMIT;