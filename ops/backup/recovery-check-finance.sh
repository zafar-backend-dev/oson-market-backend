#!/usr/bin/env bash
set -Eeuo pipefail
unset PGPASSWORD
: "${PGDATABASE:?}"
[[ $# == 1 && $1 =~ ^oson_restore_[a-f0-9]{32}$ && $1 != "$PGDATABASE" ]]
for database in "$PGDATABASE" "$1"; do
  result=$(psql -XqAtw -v ON_ERROR_STOP=1 -d "$database" <<'SQL'
BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;
SELECT EXISTS (
    SELECT 1 FROM public.orders
    WHERE status IS NULL OR status::text NOT IN ('PICKED_UP','DELIVERED','CANCELLED')
);
SELECT format('SELECT EXISTS (SELECT 1 FROM %I.%I);', n.nspname, c.relname)
FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE n.nspname = 'public' AND c.relkind IN ('r','p')
  AND c.relname ~* '(payment|refund|transaction)'
\gexec
COMMIT;
SQL
  )
  if grep -qx t <<< "$result"; then
    echo 'An active order or financial records require reconciliation before switching.' >&2
    exit 3
  fi
  if [[ ! $result =~ ^f($|$'\n') ]] || grep -qvx f <<< "$result"; then
    echo 'Financial preflight returned an unexpected result.' >&2
    exit 1
  fi
done
