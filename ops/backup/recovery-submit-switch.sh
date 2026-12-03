#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
export PATH=/usr/sbin:/usr/bin:/sbin:/bin
[[ $EUID == 0 && $# == 0 ]]
state=/var/lib/osonmarket-recovery
control=/var/lib/osonmarket-recovery-control
request=$state/switch-request
exec 9>"$control/submit.lock"
flock -n 9 || exit 0
[[ -f $request && ! -L $request && $(stat -Lc %s -- "$request") == 33 ]]
job=$(head -c 33 -- "$request")
[[ $job =~ ^[a-f0-9]{32}$ ]]
[[ ! -e $control/inflight || $(<"$control/inflight") == "$job" ]]
[[ -f $state/status/maintenance && $(head -c 32 -- "$state/status/$job") == DATA_MATCHED ]]
systemctl --no-pager --no-block start "osonmarket-recovery-switch@$job.service"
rm -- "$request"
sync -f -- "$state"
