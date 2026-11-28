#!/usr/bin/env bash
# Conservative cutover gate. Any unexplained business data drift blocks a switch.
set -Eeuo pipefail
umask 077
export LC_ALL=C
unset PGPASSWORD
: "${PGDATABASE:?}"
[[ $# == 1 && $1 =~ ^oson_restore_[a-f0-9]{32}$ && $1 != "$PGDATABASE" ]]
candidate=$1
schema_hash() {
  pg_dump --no-password --schema-only --no-owner --no-privileges --dbname="$1" |
    sed -E '/^\\(un)?restrict [a-zA-Z0-9]+$/d' | sha256sum
}
source_schema=$(schema_hash "$PGDATABASE")
target_schema=$(schema_hash "$candidate")
different=0
if [[ $source_schema != "$target_schema" ]]; then
  echo 'Source and candidate schema differ. Review changes before switching.' >&2
  different=1
fi
snapshot() {
  psql -XqAtw -v ON_ERROR_STOP=1 -d "$1" <<'SQL'
BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;
SELECT format(
  'SELECT %L || '':'' || count(*) || '':'' || coalesce(encode(sha256(convert_to(string_agg(h, '''' ORDER BY h COLLATE "C"), ''UTF8'')), ''hex''), ''empty'') FROM (SELECT encode(sha256(convert_to(to_jsonb(t)::text, ''UTF8'')), ''hex'') h FROM %I.%I t) rows',
  n.nspname || '.' || c.relname, n.nspname, c.relname)
FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE c.relkind IN ('r','p') AND n.nspname = 'public'
ORDER BY n.nspname COLLATE "C", c.relname COLLATE "C"
\gexec
COMMIT;
SQL
}
source_snapshot=$(snapshot "$PGDATABASE")
target_snapshot=$(snapshot "$candidate")
[[ -n $source_snapshot && -n $target_snapshot ]]
declare -A source_rows=() target_rows=()
while IFS=: read -r table count hash; do source_rows["$table"]="$count:$hash"; done <<< "$source_snapshot"
while IFS=: read -r table count hash; do target_rows["$table"]="$count:$hash"; done <<< "$target_snapshot"
for table in "${!source_rows[@]}"; do
  source_value=${source_rows[$table]}
  target_value=${target_rows[$table]:-missing}
  [[ $source_value == "$target_value" ]] && continue
  different=1
  case "$table" in
    public.*payment*|public.*refund*|public.*order*) category=ORDER_OR_FINANCIAL_DATA ;;
    public.users|public.*token*|public.*verification*|public.*deletion*) category=IDENTITY_OR_SESSION_DATA ;;
    *) category=APPLICATION_DATA ;;
  esac
  printf 'DIFFERENCE category=%s table=%s current_rows=%s restored_rows=%s\n' \
    "$category" "$table" "${source_value%%:*}" "${target_value%%:*}"
done
for table in "${!target_rows[@]}"; do
  [[ -v 'source_rows[$table]' ]] && continue
  different=1
  printf 'DIFFERENCE category=RESTORED_ONLY_TABLE table=%s\n' "$table"
done
if (( different )); then
  echo 'Differences may reflect changes since the backup. Review is required before switching.' >&2
  exit 3
fi
