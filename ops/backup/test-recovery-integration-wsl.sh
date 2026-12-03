#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
scripts=$(cd -- "$(dirname -- "$0")" && pwd -P)
backend=$(cd -- "$scripts/../.." && pwd -P)
evidence=$(mktemp -d /var/tmp/oson-recovery-integration.XXXXXXXX)
declare -A results=()
names=(
  'Java backend compilation'
  'Admin restore API authentication'
  'Wrong password and OTP rejected'
  'OTP reuse rejected'
  'Parallel restore request rejected'
  'Archive SHA-256 verification'
  'Automatic systemd dispatcher and switch handoff'
  'Maintenance Mode'
  'Independent monitor while Java is stopped'
  'Independent monitor authentication'
  'Ledger and checkpoint mismatch rejected'
  'Deleted account stays deleted'
  'Old access and refresh tokens return HTTP 401'
  'Unreconciled financial operations block switch'
  'Data differences block switch'
  'Successful database switch'
  'Java restart and readiness'
  'Automatic rollback after readiness failure'
  'Old sessions rejected after rollback'
  'Original database preserved'
  'Safe rollback after interruption'
  'Maintenance ends after verified restore or rollback'
  'Maintenance retained after failed rollback'
  'Real browser admin restore'
)
finish() {
  local rc=$? i
  for i in "${!names[@]}"; do
    printf '%02d %-10s %s\n' "$((i + 1))" "${results[$i]:-NOT TESTED}" "${names[$i]}"
  done | tee "$evidence/results.log"
  printf 'EXIT=%s EVIDENCE=%s\n' "$rc" "$evidence"
}
trap finish EXIT

for script in recovery-{candidate,dispatch,submit-switch,switch,compare,check-finance,verify-ledger}.sh \
    test-recovery-{postgres,monitor}-wsl.sh; do
  bash -n "$scripts/$script" >> "$evidence/bash.log" 2>&1
done

if [[ ${1:-} != --skip-compile ]] && command -v mvn > /dev/null && command -v javac > /dev/null; then
  mkdir "$evidence/backend"
  cp -- "$backend/pom.xml" "$evidence/backend/"
  cp -R -- "$backend/src" "$evidence/backend/"
  if (cd "$evidence/backend" && mvn -B --no-transfer-progress -DskipTests compile) > "$evidence/compile.log" 2>&1; then
    results[0]=PASSED
  else
    results[0]=FAILED
    tail -n 20 "$evidence/compile.log" >&2
    exit 1
  fi
fi
if [[ -n ${OSON_RECOVERY_HTTP_FIXTURE:-} ]] && command -v python3 >/dev/null; then
  http_exit=0
  python3 "$scripts/test-recovery-http.py" "$OSON_RECOVERY_HTTP_FIXTURE" > "$evidence/http.log" 2>&1 || http_exit=$?
  while read -r marker number status; do
    if [[ $marker == RESULT && $number =~ ^(02|03|04|05)$ && $status =~ ^(PASSED|FAILED)$ ]]; then
      results[$((10#$number - 1))]=$status
    fi
  done < "$evidence/http.log"
  (( http_exit == 0 )) || tail -n 20 "$evidence/http.log" >&2
fi
if [[ $EUID != 0 ]] && command -v nginx >/dev/null && command -v curl >/dev/null; then
  monitor_exit=0
  bash "$scripts/test-recovery-monitor-wsl.sh" > "$evidence/monitor.log" 2>&1 || monitor_exit=$?
  while read -r marker number status; do
    if [[ $marker == RESULT && $number =~ ^(08|09|10)$ && $status =~ ^(PASSED|FAILED)$ ]]; then
      results[$((10#$number - 1))]=$status
    fi
  done < "$evidence/monitor.log"
  (( monitor_exit == 0 )) || tail -n 20 "$evidence/monitor.log" >&2
fi

if [[ -x /usr/lib/postgresql/16/bin/initdb ]] && command -v sudo >/dev/null; then
  postgres_exit=0
  sudo bash "$scripts/test-recovery-postgres-wsl.sh" > "$evidence/postgres.log" 2>&1 || postgres_exit=$?
  while read -r marker number status; do
    if [[ $marker == RESULT && $number =~ ^(06|11|14|15)$ && $status =~ ^(PASSED|FAILED)$ ]]; then
      results[$((10#$number - 1))]=$status
    fi
  done < "$evidence/postgres.log"
  (( postgres_exit == 0 )) || tail -n 20 "$evidence/postgres.log" >&2
fi
incomplete=false
for i in "${!names[@]}"; do
  case ${results[$i]:-NOT TESTED} in
    FAILED) exit 1 ;;
    PASSED) ;;
    *) [[ $i == 0 && ${1:-} == --skip-compile ]] || incomplete=true ;;
  esac
done
if [[ $incomplete == true ]]; then exit 2; fi
