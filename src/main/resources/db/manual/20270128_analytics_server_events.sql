-- Stage 3.10.6.1
-- Independent authoritative server analytics.
-- Manual migration. Do not apply automatically.

BEGIN;

CREATE TABLE public.analytics_server_events (
    event_id UUID PRIMARY KEY,

    subject_id UUID NOT NULL
        REFERENCES public.analytics_subjects(id)
        ON DELETE CASCADE,

    event_type VARCHAR(64) NOT NULL
        REFERENCES public.analytics_event_types(code),

    entity_type VARCHAR(32) NOT NULL,

    entity_id UUID NOT NULL,

    occurred_at TIMESTAMPTZ NOT NULL,

    received_at TIMESTAMPTZ NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_analytics_server_event_kind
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
        ),

    CONSTRAINT uq_analytics_server_business_event
        UNIQUE (
            entity_type,
            entity_id,
            event_type
        )
);

CREATE INDEX idx_analytics_server_subject_time
    ON public.analytics_server_events (
        subject_id,
        occurred_at DESC
    );

CREATE INDEX idx_analytics_server_type_time
    ON public.analytics_server_events (
        event_type,
        occurred_at DESC
    );

CREATE INDEX idx_analytics_server_time
    ON public.analytics_server_events (
        occurred_at DESC
    );

COMMENT ON TABLE public.analytics_server_events IS
    'Authoritative business events independent of client sessions';

COMMENT ON COLUMN public.analytics_server_events.entity_id IS
    'Internal business UUID used for correlation and deduplication';

COMMIT;