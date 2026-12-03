#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
[[ $EUID == 0 ]]
scripts=$(cd -- "$(dirname -- "$0")" && pwd -P)
pg=/usr/lib/postgresql/16/bin
root=$(mktemp -d /var/lib/oson-recovery-gates.XXXXXXXX)
cleanup() {
  runuser -u postgres -- "$pg/pg_ctl" -D "$root/data" -m fast -w stop || true
  printf 'POSTGRES_EVIDENCE=%s\n' "$root"
}
trap cleanup EXIT
chmod 0711 "$root"
install -d -m 0700 -o postgres "$root/data" "$root/socket" "$root/backups" "$root/state" "$root/gnupg"
install -d -m 0755 "$root/scripts"
install -m 0644 "$scripts"/{backup,common,restore,recovery-candidate,recovery-verify-ledger,ledger-checkpoint,recovery-check-finance,recovery-compare}.sh "$root/scripts/"
scripts="$root/scripts"
runuser -u postgres -- "$pg/initdb" -D "$root/data" --auth-local=peer --auth-host=scram-sha-256 > "$root/initdb.log"
runuser -u postgres -- "$pg/pg_ctl" -D "$root/data" -l "$root/data/server.log" \
  -o "-c listen_addresses='' -c unix_socket_directories=$root/socket -c unix_socket_permissions=0700" -w start
candidate=oson_restore_11111111111111111111111111111111
as_postgres() {
  runuser -u postgres -- env -i PATH="$pg:/usr/bin:/bin" PGHOST="$root/socket" PGPORT=5432 \
    PGUSER=postgres PGDATABASE=source_fixture "$@"
}
sql() { as_postgres psql -XqAtw -v ON_ERROR_STOP=1 -d "$1" -c "$2"; }
sql postgres 'CREATE DATABASE source_fixture'
sql postgres "CREATE DATABASE $candidate"
sql postgres 'CREATE DATABASE ledger_fixture'
for database in source_fixture "$candidate"; do
  sql "$database" "CREATE TABLE orders(id integer PRIMARY KEY, status text NOT NULL); INSERT INTO orders VALUES (1,'DELIVERED');"
  sql "$database" 'CREATE TABLE refunds(id integer PRIMARY KEY)'
done
sql ledger_fixture 'CREATE TABLE public.oson_erasure_ledger(account_id uuid PRIMARY KEY)'
printf '[recovery-ledger]\nhost=%s\nport=5432\nuser=postgres\n' "$root/socket" > "$root/ledger.conf"
printf '' | sha256sum | cut -d ' ' -f 1 > "$root/checkpoint"
chmod 0644 "$root/ledger.conf" "$root/checkpoint"
ledger() {
  as_postgres env OSON_RECOVERY_CHECKPOINT_FILE="$root/checkpoint" \
    OSON_RECOVERY_LEDGER_SERVICE_FILE="$root/ledger.conf" OSON_RECOVERY_LEDGER_DATABASE=ledger_fixture \
    bash "$scripts/recovery-verify-ledger.sh"
}
expect_code() {
  local expected=$1 actual=0
  shift
  "$@" || actual=$?
  [[ $actual == "$expected" ]]
}
openssl rand -hex 32 > "$root/passphrase"
chown postgres "$root/passphrase"
trap 'rm -f -- "$root/passphrase"; cleanup' EXIT
recovery() {
  as_postgres env OSON_BACKUP_DIR="$root/backups" OSON_RECOVERY_STATE_DIR="$root/state" \
    GNUPGHOME="$root/gnupg" OSON_BACKUP_PASSPHRASE="$root/passphrase" \
    OSON_RESTORE_OWNER=postgres bash "$scripts/$1" "${@:2}"
}
check_checksum() {
  local archive_path archive checksum good bad actual
  recovery backup.sh || return
  archive_path=$(find "$root/backups" -maxdepth 1 -name '*.dump.gpg' -print -quit) || return
  [[ -n $archive_path ]] || return
  archive=${archive_path##*/}
  checksum=$(sha256sum -- "$archive_path") || return
  checksum=${checksum%% *}
  good=22222222222222222222222222222222
  bad=33333333333333333333333333333333
  recovery recovery-candidate.sh "$good" "$archive" "$checksum" || return
  [[ $(<"$root/state/$good/phase") == CANDIDATE_RESTORED ]] || return
  [[ $checksum != "$(printf '%064d' 0)" ]] || return
  expect_code 1 recovery recovery-candidate.sh "$bad" "$archive" "$(printf '%064d' 0)" || return
  [[ $(<"$root/state/$bad/phase") == FAILED && ! -e $root/state/$bad/restore.log ]] || return
  actual=$(sql postgres "SELECT count(*) FROM pg_database WHERE datname='oson_restore_$bad'") || return
  [[ $actual == 0 ]]
}
if check_checksum; then echo 'RESULT 06 PASSED'; else echo 'RESULT 06 FAILED'; fi
if ledger && sql ledger_fixture "INSERT INTO public.oson_erasure_ledger VALUES ('00000000-0000-4000-8000-000000000041')" &&
   expect_code 1 ledger; then echo 'RESULT 11 PASSED'; else echo 'RESULT 11 FAILED'; fi
finance() { as_postgres bash "$scripts/recovery-check-finance.sh" "$candidate"; }
if finance && sql source_fixture 'INSERT INTO refunds VALUES (1)' &&
   expect_code 3 finance && sql source_fixture 'DELETE FROM refunds' &&
   sql source_fixture "UPDATE orders SET status='PROCESSING'" && expect_code 3 finance &&
   sql source_fixture "UPDATE orders SET status='DELIVERED'"; then
  echo 'RESULT 14 PASSED'
else
  echo 'RESULT 14 FAILED'
fi
compare() { as_postgres bash "$scripts/recovery-compare.sh" "$candidate"; }
if compare && sql source_fixture "INSERT INTO orders VALUES (2,'DELIVERED')" &&
   expect_code 3 compare; then echo 'RESULT 15 PASSED'; else echo 'RESULT 15 FAILED'; fi
