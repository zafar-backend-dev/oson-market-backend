#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
[[ $EUID == 0 && $(cat /proc/1/comm) == systemd ]]
scripts=$(cd -- "$(dirname -- "$0")" && pwd -P)
pg=/usr/lib/postgresql/16/bin
for cmd in java gpg systemd-run runuser; do command -v "$cmd" >/dev/null; done
for file in recovery-candidate.sh restore.sh backup.sh common.sh; do bash -n "$scripts/$file"; done
# PrivateTmp hides the host's /tmp and /var/tmp from the worker.
root=$(mktemp -d /var/lib/oson-recovery-test.XXXXXXXX)
tag="oson-recovery-test-${root##*.}"
units=()
cleanup() {
  local rc=$?
  if (("${#units[@]}")); then
    systemctl --no-pager stop "${units[@]}" >/dev/null 2>&1 || true
    for test_unit in "${units[@]}"; do
      journalctl --no-pager -u "$test_unit" > "$root/$test_unit.log" 2>&1 || true
      if systemctl --no-pager is-active --quiet "$test_unit"; then
        printf 'Cleanup failed: %s is still active\n' "$test_unit" >&2
        rc=1
      fi
    done
  fi
  runuser -u postgres -- "$pg/pg_ctl" -D "$root/pg" -m immediate stop >/dev/null 2>&1 || true
  if runuser -u postgres -- "$pg/pg_ctl" -D "$root/pg" status >/dev/null 2>&1; then
    echo 'Cleanup failed: isolated PostgreSQL is still running' >&2
    rc=1
  fi
  rm -f -- "$root/passphrase"
  printf 'EXIT=%s EVIDENCE=%s\n' "$rc" "$root"
  exit "$rc"
}
trap cleanup EXIT
trap 'printf "FAILED line %s\n" "$LINENO" >&2' ERR
chmod 0711 "$root"
install -d -m 0700 -o postgres "$root/pg" "$root/socket" "$root/state" "$root/backups" "$root/gnupg" "$root/scripts"
install -m 0644 "$scripts"/{recovery-candidate,restore,backup,common}.sh "$root/scripts/"
openssl rand -hex 32 > "$root/passphrase"
chown postgres "$root/passphrase"
runuser -u postgres -- "$pg/initdb" -D "$root/pg" --auth-local=peer --auth-host=scram-sha-256 > "$root/initdb.log"
runuser -u postgres -- "$pg/pg_ctl" -D "$root/pg" -l "$root/pg/server.log" \
  -o "-c listen_addresses='' -c unix_socket_directories=$root/socket -c unix_socket_permissions=0700" -w start
export PGHOST="$root/socket" PGPORT=5432 PGDATABASE=live_fixture PGUSER=postgres
sql() { runuser -u postgres -- "$pg/psql" -XqAtw -v ON_ERROR_STOP=1 -d "$1" -c "$2"; }
sql postgres 'CREATE ROLE candidate_owner'
sql postgres 'CREATE DATABASE live_fixture'
sql live_fixture "CREATE TABLE fixture(id integer PRIMARY KEY, name text NOT NULL); INSERT INTO fixture VALUES (1,'archived');"
export OSON_BACKUP_DIR="$root/backups" OSON_RECOVERY_STATE_DIR="$root/state" \
  GNUPGHOME="$root/gnupg" OSON_BACKUP_PASSPHRASE="$root/passphrase" OSON_RESTORE_OWNER=candidate_owner
runuser -u postgres --preserve-environment -- bash "$root/scripts/backup.sh" > "$root/seed.log"
archive=$(basename "$(find "$root/backups" -maxdepth 1 -name '*.dump.gpg' -print -quit)")
sql live_fixture "UPDATE fixture SET name='current';"
bad=osonmarket-20000101T000000Z-corrupt0.dump.gpg
printf 'not a GnuPG archive\n' > "$root/backups/$bad"
chown postgres "$root/backups/$bad"

# A separate Java process represents a backend lifecycle without touching
# existing Java services or opening an HTTP port.
cat > "$root/BackendFixture.java" <<'JAVA'
class BackendFixture {
    public static void main(String[] args) throws Exception {
        Thread.sleep(Long.MAX_VALUE);
    }
}
JAVA
chmod 0644 "$root/BackendFixture.java"
java_unit="$tag-java.service"
units+=("$java_unit")
systemd-run --quiet --unit="$java_unit" --uid=postgres "$(command -v java)" "$root/BackendFixture.java"
systemctl --no-pager is-active --quiet "$java_unit"
submit() {
  local job=$1
  unit="$tag-$job.service"
  units+=("$unit")
  systemd-run --quiet --no-block --unit="$unit" --uid=postgres \
    --property=Type=oneshot --property=RemainAfterExit=yes --property=TimeoutStartSec=90 \
    --property=NoNewPrivileges=yes --property=ProtectSystem=strict --property=ProtectHome=yes --property=PrivateTmp=yes \
    --property="ReadWritePaths=$root/state $root/backups $root/gnupg" \
    --setenv="PGHOST=$PGHOST" --setenv="PGPORT=$PGPORT" --setenv="PGDATABASE=$PGDATABASE" --setenv="PGUSER=$PGUSER" \
    --setenv="OSON_BACKUP_DIR=$OSON_BACKUP_DIR" --setenv="OSON_RECOVERY_STATE_DIR=$OSON_RECOVERY_STATE_DIR" \
    --setenv="GNUPGHOME=$GNUPGHOME" --setenv="OSON_BACKUP_PASSPHRASE=$OSON_BACKUP_PASSPHRASE" \
    --setenv="OSON_RESTORE_OWNER=$OSON_RESTORE_OWNER" \
    /bin/bash "$root/scripts/recovery-candidate.sh" "$job" "$2"
}
job_id() { openssl rand -hex 16; }
await_phase() {
  local job=$1 expected=$2 phase=MISSING active=unknown result=unknown i logfile
  local job_dir="$root/state/$job" service="$tag-$job.service"
  for ((i=0; i<900; i++)); do
    if [[ -f $job_dir/phase ]]; then phase=$(<"$job_dir/phase"); fi
    if [[ $phase == "$expected" ]]; then return 0; fi
    active=$(systemctl --no-pager show "$service" -p ActiveState --value)
    if [[ $phase == FAILED || $active == failed ]]; then break; fi
    sleep .1
  done
  result=$(systemctl --no-pager show "$service" -p Result --value)
  printf 'Job %s: expected=%s phase=%s state=%s result=%s\n' "$job" "$expected" "$phase" "$active" "$result" >&2
  for logfile in "$job_dir"/{backup,restore}.log; do
    if [[ -f $logfile ]]; then tail -n 12 -- "$logfile" >&2; fi
  done
  return 1
}
await_success() {
  local service=$1 i
  for ((i=0; i<100; i++)); do
    if systemctl --no-pager is-active --quiet "$service"; then
      [[ $(systemctl --no-pager show "$service" -p Result --value) == success &&
         $(systemctl --no-pager show "$service" -p ExecMainStatus --value) == 0 ]]
      return
    fi
    sleep .1
  done
  return 1
}
hold_dump() {
  lock_name="$tag-$1"
  sql live_fixture "SET application_name='$lock_name'; BEGIN; LOCK fixture IN ACCESS EXCLUSIVE MODE; SELECT pg_sleep(120);" > "$root/lock-$1.log" 2>&1 &
  for ((i=0; i<100; i++)); do
    [[ $(sql postgres "SELECT count(*) FROM pg_locks JOIN pg_stat_activity USING(pid) WHERE application_name='$lock_name' AND mode='AccessExclusiveLock' AND granted;") == 1 ]] && return
    sleep .1
  done
  return 1
}
release_dump() {
  sql postgres "SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE application_name='$lock_name';" >/dev/null
}
hold_dump first
first=$(job_id)
submit "$first" "$archive"
first_unit=$unit
await_phase "$first" CREATING_SAFETY_BACKUP
systemctl --no-pager stop "$java_unit"
if systemctl --no-pager is-active --quiet "$java_unit"; then exit 1; fi
parallel=$(job_id)
submit "$parallel" "$archive"
for ((i=0; i<100; i++)); do
  [[ $(systemctl --no-pager show "$unit" -p Result --value) == exit-code ]] && break
  sleep .1
done
[[ $(systemctl --no-pager show "$unit" -p Result --value) == exit-code && ! -e $root/state/$parallel ]]
[[ $(systemctl --no-pager show "$unit" -p ExecMainStatus --value) == 1 ]]
journalctl --no-pager -u "$unit" -o cat | grep -Fx 'Another recovery job is active.'
[[ $(<"$root/state/$first/phase") == CREATING_SAFETY_BACKUP ]]
echo 'OK: parallel worker exited 1 while the original job retained the lock'
release_dump
await_phase "$first" CANDIDATE_RESTORED
await_success "$first_unit"
[[ $(sql "oson_restore_$first" 'SELECT name FROM fixture WHERE id=1') == archived ]]
[[ $(sql live_fixture 'SELECT name FROM fixture WHERE id=1') == current ]]
safe_archive=$(sed -n 's/^Verified backup published: //p' "$root/state/$first/backup.log")
[[ -n $safe_archive && $safe_archive != "$archive" ]]
runuser -u postgres --preserve-environment -- bash -c '
  set -euo pipefail
  gpg --batch --no-tty --pinentry-mode loopback --passphrase-file "$OSON_BACKUP_PASSPHRASE" --decrypt "$1" |
    /usr/lib/postgresql/16/bin/pg_restore --data-only --table=fixture --file=-
' _ "$root/backups/$safe_archive" > "$root/safety-fixture.sql"
grep -Fx $'1\tcurrent' "$root/safety-fixture.sql"
echo 'OK: independent systemd worker, Java stop, parallel lock, encrypted safety backup, isolated restore'

corrupt=$(job_id)
submit "$corrupt" "$bad"
await_phase "$corrupt" FAILED
[[ $(sql postgres "SELECT count(*) FROM pg_database WHERE datname='oson_restore_$corrupt'") == 0 ]]
[[ $(sql live_fixture 'SELECT name FROM fixture WHERE id=1') == current ]]
echo 'OK: corrupt archive rejected and original data unchanged'

hold_dump interrupted
interrupted=$(job_id)
submit "$interrupted" "$archive"
await_phase "$interrupted" CREATING_SAFETY_BACKUP
systemctl --no-pager stop "$unit"
release_dump
[[ $(<"$root/state/$interrupted/phase") == FAILED ]]
[[ $(sql live_fixture 'SELECT name FROM fixture WHERE id=1') == current ]]
retry=$(job_id)
submit "$retry" "$archive"
await_phase "$retry" CANDIDATE_RESTORED
await_success "$unit"
[[ $(<"$root/state/$interrupted/phase") == FAILED ]]
[[ $(sql "oson_restore_$retry" 'SELECT name FROM fixture WHERE id=1') == archived ]]
[[ $(sql live_fixture 'SELECT name FROM fixture WHERE id=1') == current ]]
echo 'OK: interrupted phase retained and fresh retry restored safely'
