BEGIN TRANSACTION READ ONLY;
DO $preflight$
DECLARE
    missing text;
BEGIN
    SELECT string_agg(required.table_name || '.' || required.column_name, ', ' ORDER BY 1)
      INTO missing
      FROM (VALUES
        ('auth_verification_codes','id'), ('auth_verification_codes','email'),
        ('auth_verification_codes','user_id'), ('auth_verification_codes','purpose'),
        ('auth_verification_codes','code_hash'), ('auth_verification_codes','attempts'),
        ('auth_verification_codes','issued_at'), ('auth_verification_codes','expires_at'),
        ('auth_verification_codes','consumed_at'), ('auth_verification_codes','credential_version'),
        ('account_deletion_requests','account_id'), ('account_deletion_requests','verified_at'),
        ('account_deletion_requests','status'), ('account_deletion_requests','receipt'),
        ('account_deletion_requests','completed_at'), ('account_deletion_requests','next_attempt_at'),
        ('account_deletion_orders','account_id'), ('account_deletion_orders','order_id'),
        ('security_retention_events','event_type'), ('orders','retention_hold'),
        ('users','credential_version'), ('order_push_devices','user_id')
      ) AS required(table_name,column_name)
      LEFT JOIN information_schema.columns c
        ON c.table_schema = current_schema()
       AND c.table_name = required.table_name AND c.column_name = required.column_name
     WHERE c.column_name IS NULL;
    IF missing IS NOT NULL THEN
        RAISE EXCEPTION 'Required schema missing: %', missing;
    END IF;
    IF EXISTS (
        SELECT FROM information_schema.columns
        WHERE table_schema = current_schema() AND table_name = 'auth_verification_codes'
          AND ((column_name = 'code_hash' AND character_maximum_length < 60)
            OR (column_name = 'purpose' AND character_maximum_length < 21))
    ) THEN
        RAISE EXCEPTION 'Challenge column length is insufficient';
    END IF;
    IF EXISTS (
        SELECT FROM pg_constraint
        WHERE conrelid = 'auth_verification_codes'::regclass AND contype = 'c'
          AND pg_get_constraintdef(oid) ~* '\mpurpose\M'
          AND pg_get_constraintdef(oid) NOT LIKE '%account-deletion-link%'
    ) THEN
        RAISE EXCEPTION 'Production purpose constraint needs review';
    END IF;
END
$preflight$;
SELECT count(*) AS deletion_requests_in_progress
FROM account_deletion_requests WHERE status <> 'COMPLETED';
ROLLBACK;
