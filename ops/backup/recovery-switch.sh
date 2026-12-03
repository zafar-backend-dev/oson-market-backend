#!/usr/bin/env bash
# Run from a dedicated operator service. Never grant the web process sudo.
set -Eeuo pipefail
umask 077
export PATH=/usr/sbin:/usr/bin:/sbin:/bin
unset PGPASSWORD
[[ $EUID == 0 && $# == 1 && $1 =~ ^[a-f0-9]{32}$ ]]
job=$1
scripts=$(cd -- "$(dirname -- "$0")" && pwd -P)
: "${PGDATABASE:?Original database}"
: "${OSON_RECOVERY_JDBC_PREFIX:?JDBC prefix ending in slash}"
: "${OSON_RECOVERY_PROBE_PORT:?Dedicated local Java port}"
: "${OSON_RECOVERY_PROBE_HEADER:?Root-only curl header file}"
[[ $PGDATABASE =~ ^[a-z_][a-z0-9_]{0,62}$ ]]
[[ $OSON_RECOVERY_JDBC_PREFIX =~ ^jdbc:postgresql://127\.0\.0\.1:[0-9]{1,5}/$ ]]
[[ $OSON_RECOVERY_PROBE_PORT =~ ^[0-9]{4,5}$ ]]
case "$OSON_RECOVERY_PROBE_PORT" in 8410|8411|8430) exit 1;; esac
[[ $(stat -c '%u:%a' -- "$OSON_RECOVERY_PROBE_HEADER") == 0:600 ]]
candidate=oson_restore_$job
[[ $candidate != "$PGDATABASE" ]]
state=/var/lib/osonmarket-recovery
control=/var/lib/osonmarket-recovery-control
public_status=/var/lib/osonmarket-recovery-switch-status
marker=$state/status/maintenance
unit=osonmarket-recovery-java.service
[[ ! -L $control && $(stat -c '%u:%a' -- "$control") == 0:700 ]]
[[ ! -L $public_status && $(stat -c '%u:%a' -- "$public_status") == 0:755 ]]
[[ -f $marker && ! -L $marker ]]
exec 9>"$control/switch.lock"
flock -n 9

atomic_write() {
  local file=$1 value=$2 temporary
  temporary=$(mktemp "$file.XXXXXXXX") || return
  printf '%s\n' "$value" > "$temporary" || return
  if [[ $file == "$public_status/"* ]]; then chmod 0644 -- "$temporary" || return; fi
  sync -f -- "$temporary" || return
  mv -fT -- "$temporary" "$file" || return
  sync -f -- "$(dirname -- "$file")"
}
status() {
  atomic_write "$public_status/$job" "$1"
}
generation() {
  local identity
  identity=$(psql -XqAtw -v ON_ERROR_STOP=1 -d "$1" -c \
    "SELECT current_setting('osonmarket.restore_generation', true) WHERE current_setting('osonmarket.restore_required', true) = 'on'") || return
  [[ $identity =~ ^[a-f0-9-]{36}$ ]] || return 1
  printf '%s\n' "$identity"
}
start_and_verify() {
  local database=$1 expected=$2 response attempt
  atomic_write "$control/backend.env" "SPRING_DATASOURCE_URL=$OSON_RECOVERY_JDBC_PREFIX$database" || return
  systemctl --no-pager restart "$unit" || return
  for ((attempt=0; attempt<60; attempt++)); do
    if response=$(curl --noproxy '*' --fail --silent --max-time 2 \
        --header "@$OSON_RECOVERY_PROBE_HEADER" "http://127.0.0.1:$OSON_RECOVERY_PROBE_PORT/internal/recovery-ready") &&
        [[ $response == "$database:$expected" ]]; then
      return 0
    fi
    sleep 1
  done
  return 1
}
finish() {
  status "$1" || return
  rm -- "$control/inflight" || return
  sync -f -- "$control" || return
  rm -- "$marker"
}
rollback() {
  status ROLLING_BACK
  if bash "$scripts/recovery-verify-ledger.sh" &&
      psql -Xqw -v ON_ERROR_STOP=1 -v original="$PGDATABASE" -d postgres <<'SQL' &&
SELECT format('ALTER DATABASE %I SET osonmarket.restore_generation TO %L', :'original', gen_random_uuid()::text)
\gexec
SQL
      original_generation=$(generation "$PGDATABASE") &&
      start_and_verify "$PGDATABASE" "$original_generation" &&
      bash "$scripts/recovery-verify-ledger.sh"; then
    finish ROLLED_BACK
  else
    status ROLLBACK_BLOCKED
    return 1
  fi
}

if [[ -f $control/inflight ]]; then
  [[ $(<"$control/inflight") == "$job" ]]
  rollback
  exit
fi

[[ $(<"$state/status/$job") == DATA_MATCHED ]]
original_generation=$(generation "$PGDATABASE")
candidate_generation=$(generation "$candidate")
[[ $original_generation != "$candidate_generation" ]]
atomic_write "$control/inflight" "$job"
status VERIFYING_SWITCH
if systemctl --no-pager stop "$unit" &&
   bash "$scripts/recovery-verify-ledger.sh" &&
   bash "$scripts/recovery-compare.sh" "$candidate" &&
   bash "$scripts/recovery-check-finance.sh" "$candidate" &&
   status STARTING_CANDIDATE &&
   start_and_verify "$candidate" "$candidate_generation" &&
   bash "$scripts/recovery-verify-ledger.sh"; then
  finish SWITCHED
else
  rollback
fi
