BEGIN;
CREATE TABLE IF NOT EXISTS public.account_security_devices (
    user_id uuid NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
    device_hash bytea NOT NULL CHECK (octet_length(device_hash) = 32),
    PRIMARY KEY (user_id, device_hash)
);
COMMIT;
