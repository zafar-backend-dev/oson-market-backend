#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
: "${OSON_RECOVERY_INBOX:?}"
: "${OSON_RECOVERY_STATE_DIR:?}"
[[ $EUID != 0 && $OSON_RECOVERY_INBOX = /* && $OSON_RECOVERY_STATE_DIR = /* ]]
pending=$OSON_RECOVERY_INBOX/pending
exec 9>"$OSON_RECOVERY_STATE_DIR/dispatch.lock"
flock -n 9 || exit 0
[[ -e $pending ]] || exit 0
[[ -f $pending && ! -L $pending ]]
mapfile -t request < "$pending"
[[ ${#request[@]} == 4 ]]
job=${request[0]}
[[ $job =~ ^[a-f0-9]{32}$ && ${request[2]} =~ ^[a-f0-9]{64}$ &&
   ${request[3]} =~ ^[a-f0-9-]{36}$ ]]
receipt="$OSON_RECOVERY_STATE_DIR/$job.request"
export OSON_RECOVERY_STATUS_DIR="$OSON_RECOVERY_STATE_DIR/status"
install -d -m 0755 -- "$OSON_RECOVERY_STATUS_DIR"
publish_status() {
  local temporary="$OSON_RECOVERY_STATUS_DIR/.$job.dispatch"
  printf '%s\n' "$1" > "$temporary"
  chmod 0644 -- "$temporary"
  mv -fT -- "$temporary" "$OSON_RECOVERY_STATUS_DIR/$job"
}
if [[ -e $receipt ]]; then
  if [[ ! -e $OSON_RECOVERY_STATE_DIR/$job.exit ]]; then
    publish_status INTERRUPTED
  fi
  rm -- "$pending"
  exit 0
fi
install -m 0600 -- "$pending" "$receipt"
sync -f -- "$receipt"
if [[ ${OSON_RECOVERY_ENABLE_MAINTENANCE:-false} == true ]]; then
  # Keep the marker until a validated cutover or operator-confirmed recovery.
  install -m 0644 /dev/null "$OSON_RECOVERY_STATUS_DIR/maintenance"
  sync -f -- "$OSON_RECOVERY_STATUS_DIR"
  publish_status MAINTENANCE
  publish_status CHECKING_LEDGER
  if ! bash "$(dirname -- "$0")/recovery-verify-ledger.sh" > "$OSON_RECOVERY_STATE_DIR/$job.ledger.log" 2>&1; then
    publish_status LEDGER_CHECK_FAILED
    printf '1\n' > "$OSON_RECOVERY_STATE_DIR/$job.exit"
    sync -f -- "$OSON_RECOVERY_STATE_DIR"
    rm -- "$pending"
    exit 1
  fi
fi
result=0
reconciliation_required=false
bash "$(dirname -- "$0")/recovery-candidate.sh" "$job" "${request[1]}" "${request[2]}" || result=$?
if (( result == 0 )) && [[ ${OSON_RECOVERY_ENABLE_MAINTENANCE:-false} == true ]]; then
  publish_status COMPARING_DATA
  bash "$(dirname -- "$0")/recovery-compare.sh" "oson_restore_$job" \
    > "$OSON_RECOVERY_STATE_DIR/$job/compare.log" 2>&1 || result=$?
  if (( result == 3 )); then
    reconciliation_required=true
    publish_status RECONCILIATION_REQUIRED
  elif (( result == 0 )); then
    publish_status CHECKING_FINANCE
    bash "$(dirname -- "$0")/recovery-check-finance.sh" "oson_restore_$job" \
      > "$OSON_RECOVERY_STATE_DIR/$job/finance.log" 2>&1 || result=$?
    if (( result == 3 )); then
      reconciliation_required=true
      publish_status FINANCIAL_REVIEW_REQUIRED
    elif (( result == 0 )); then
      publish_status DATA_MATCHED
      if [[ ${OSON_RECOVERY_ENABLE_SWITCH:-false} == true ]]; then
        switch_request="$OSON_RECOVERY_STATE_DIR/switch-request"
        temporary=$(mktemp "$switch_request.XXXXXXXX")
        printf '%s\n' "$job" > "$temporary"
        sync -f -- "$temporary"
        ln -T -- "$temporary" "$switch_request"
        rm -- "$temporary"
        sync -f -- "$OSON_RECOVERY_STATE_DIR"
      fi
    fi
  fi
fi
if (( result != 0 )) && [[ $reconciliation_required == false ]]; then
  publish_status FAILED
fi
printf '%s\n' "$result" > "$OSON_RECOVERY_STATE_DIR/$job.exit"
sync -f -- "$OSON_RECOVERY_STATE_DIR"
rm -- "$pending"
exit "$result"
