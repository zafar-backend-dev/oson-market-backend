#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
: "${OSON_RECOVERY_CHECKPOINT_FILE:?}"
: "${OSON_RECOVERY_LEDGER_SERVICE_FILE:?}"
: "${OSON_RECOVERY_LEDGER_DATABASE:?}"
for path in "$OSON_RECOVERY_CHECKPOINT_FILE" "$OSON_RECOVERY_LEDGER_SERVICE_FILE"; do
  [[ $path = /* && -f $path && ! -L $path && $(stat -c %u -- "$path") == 0 ]]
  mode=$(stat -c %a -- "$path")
  (( (8#$mode & 0022) == 0 ))
done
expected=$(<"$OSON_RECOVERY_CHECKPOINT_FILE")
[[ $expected =~ ^[a-f0-9]{64}$ ]]
actual=$(env -i PATH=/usr/bin:/bin PGCONNECT_TIMEOUT=5 \
  PGOPTIONS='-c statement_timeout=10000' PGSERVICE=recovery-ledger \
  PGSERVICEFILE="$OSON_RECOVERY_LEDGER_SERVICE_FILE" PGDATABASE="$OSON_RECOVERY_LEDGER_DATABASE" \
  bash "$(dirname -- "$0")/ledger-checkpoint.sh")
[[ $actual == "$expected" ]] || { echo 'Independent deletion ledger checkpoint mismatch.' >&2; exit 1; }
