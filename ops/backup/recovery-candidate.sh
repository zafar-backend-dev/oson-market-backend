#!/usr/bin/env bash
# Run under a dedicated recovery account with an explicit, private environment.
set -Eeuo pipefail
umask 077
export PATH=/usr/sbin:/usr/bin:/sbin:/bin

[[ $# == 2 || $# == 3 ]] || { echo 'Usage: recovery-candidate.sh JOB_ID SAVED_ARCHIVE [SHA256]' >&2; exit 2; }
job=$1
archive=$2
[[ $job =~ ^[a-f0-9]{32}$ && $archive =~ ^osonmarket-[0-9]{8}T[0-9]{6}Z-[a-zA-Z0-9]{8}\.dump\.gpg$ ]]
: "${OSON_RECOVERY_STATE_DIR:?Provide a private recovery state directory}"
: "${OSON_BACKUP_DIR:?Provide the private backup directory}"
archive_dir=${OSON_RECOVERY_ARCHIVE_DIR:-$OSON_BACKUP_DIR}
for directory in "$OSON_RECOVERY_STATE_DIR" "$OSON_BACKUP_DIR" "$archive_dir"; do
  [[ $directory = /* && -d $directory && ! -L $directory ]]
  [[ $(stat -c '%u:%a' -- "$directory") == "$(id -u):700" ]]
done
[[ $EUID != 0 ]]
state=$(realpath -- "$OSON_RECOVERY_STATE_DIR")
backup=$(realpath -- "$OSON_BACKUP_DIR")
[[ $state != "$backup" ]]
source_file=$(realpath -- "$archive_dir")/$archive
job_dir=$state/$job
candidate=oson_restore_$job
scripts=$(cd -- "$(dirname -- "$0")" && pwd -P)

exec 9>"$state/recovery.lock"
flock -n 9 || { echo 'Another recovery job is active.' >&2; exit 1; }
[[ -f $source_file && ! -L $source_file ]]
[[ $(stat -c '%u:%a' -- "$source_file") == "$(id -u):600" ]]

write_phase() {
  printf '%s\n' "$1" > "$job_dir/.phase"
  sync -f -- "$job_dir/.phase"
  mv -fT -- "$job_dir/.phase" "$job_dir/phase"
  sync -f -- "$job_dir"
  if [[ -n ${OSON_RECOVERY_STATUS_DIR:-} ]]; then
    printf '%s\n' "$1" > "$OSON_RECOVERY_STATUS_DIR/.$job"
    chmod 0644 -- "$OSON_RECOVERY_STATUS_DIR/.$job"
    mv -fT -- "$OSON_RECOVERY_STATUS_DIR/.$job" "$OSON_RECOVERY_STATUS_DIR/$job"
  fi
}

# An interrupted candidate is retained for inspection. A new attempt uses a
# fresh job ID and candidate name and never overwrites or drops the old database.
mkdir -- "$job_dir"
sync -f -- "$state"
write_phase ACCEPTED
trap 'result=$?; if (( result != 0 )); then write_phase FAILED; fi' EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

printf '%s\n' "$archive" > "$job_dir/archive-name"
printf '%s\n' "$candidate" > "$job_dir/candidate-name"
cp -- "$source_file" "$job_dir/source.dump.gpg"
if [[ $# == 3 ]]; then
  [[ $3 =~ ^[a-f0-9]{64}$ ]]
  printf '%s  %s\n' "$3" "$job_dir/source.dump.gpg" | sha256sum --check --status
fi
write_phase CREATING_SAFETY_BACKUP
OSON_BACKUP_ROTATION_DRY_RUN=true bash "$scripts/backup.sh" > "$job_dir/backup.log" 2>&1
write_phase RESTORING_CANDIDATE
bash "$scripts/restore.sh" "$job_dir/source.dump.gpg" "$candidate" > "$job_dir/restore.log" 2>&1
write_phase CANDIDATE_RESTORED
