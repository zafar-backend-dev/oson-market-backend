#!/usr/bin/env bash
# Stage the admin-managed deployment. Activation is a separate maintenance action.
set +x
set -Eeuo pipefail
umask 077
export PATH=/usr/sbin:/usr/bin:/sbin:/bin
unset BASH_ENV ENV

fail() { printf '%s\n' "$*" >&2; exit 1; }
[[ $# -eq 1 && ( $1 == --check || $1 == --stage ) ]] || fail 'Usage: install-admin-backup.sh --check | --stage'
[[ $EUID -eq 0 ]] || fail 'Run as root.'
unit=osonmarket.service
account=osonmarket
source_dir=/opt/osonmarket/oson-market-backend/ops/backup
scripts=/opt/osonmarket/backup
state=/var/lib/osonmarket-backup
config=/etc/osonmarket
secrets=$config/secrets
dropin=/etc/systemd/system/$unit.d
envfile=$config/backup.env
passfile=$secrets/backup-passphrase
pgpass=$secrets/backup.pgpass
uid=$(id -u "$account")
gid=$(id -g "$account")
[[ $uid != 0 ]] || fail 'Backup requires a non-root backend account.'
for bin in pg_dump pg_restore psql gpg openssl systemctl runuser flock; do
  command -v "$bin" >/dev/null || fail "Missing dependency: $bin"
done
[[ $(systemctl show -p LoadState --value "$unit") == loaded ]] || fail 'Backend unit is missing.'
[[ $(systemctl show -p User --value "$unit") == "$account" ]] || fail 'Unexpected backend service account.'
for legacy in osonmarket-backup.timer osonmarket-backup.service; do
  if systemctl is-active --quiet "$legacy" || systemctl is-enabled --quiet "$legacy"; then
    fail "Conflicting legacy unit: $legacy. Confirm it is retired before staging."
  fi
done
for name in common.sh backup.sh admin-operation.sh; do
  file=$source_dir/$name
  [[ -f $file && ! -L $file ]] || fail "Missing or unsafe source: $name"
  /bin/bash -n "$file"
  if grep -q $'\r' "$file"; then fail "Source must use LF line endings: $name"; fi
done
[[ ! -L /opt/osonmarket && ! -L /etc/systemd/system ]] || fail 'Unexpected symlink in installation paths.'
for path in "$scripts" "$state" "$config" "$secrets" "$dropin" "$state/.gnupg"; do
  [[ ! -L $path && ( ! -e $path || -d $path ) ]] || fail "Unsafe directory: $path"
done
for path in "$envfile" "$passfile" "$pgpass" "$dropin/40-admin-backup.conf"; do
  [[ ! -e $path && ! -L $path ]] || fail "Existing configuration preserved: $path"
done
[[ ! -e $scripts && ! -e $state && ! -e $secrets ]] || fail 'Existing backup directories preserved. Review any earlier setup first.'
for path in "$config" "$dropin"; do
  if [[ -d $path ]]; then
    [[ $(stat -c %u "$path") == 0 ]] || fail "Expected root owner: $path"
    permissions=$(stat -c %a "$path")
    (( (8#$permissions & 0022) == 0 )) || fail "Unsafe write permissions: $path"
  fi
done
printf 'Detected PostgreSQL tools: %s / %s\n' "$(pg_dump --version)" "$(pg_restore --version)"
gpg --version | sed -n '1p'
df -h /var/lib
[[ $1 == --stage ]] || exit 0

# This deploys files only and leaves systemd's running configuration untouched.
exec 9>/run/lock/osonmarket-admin-backup-install.lock
flock -n 9 || fail 'Another installer is running.'
[[ ! -e $envfile && ! -e $passfile && ! -e $pgpass && ! -e $dropin/40-admin-backup.conf ]] || fail 'Configuration appeared during preflight.'
[[ -t 0 ]] || fail 'Use an interactive terminal for private database credentials.'
read -r -p 'PostgreSQL host [127.0.0.1]: ' host
host=${host:-127.0.0.1}
[[ $host == 127.0.0.1 || $host == localhost ]] || fail 'This installer supports only the local PostgreSQL host.'
read -r -p 'PostgreSQL port [5432]: ' port
port=${port:-5432}
[[ $port =~ ^[1-9][0-9]{0,4}$ ]] && (( port <= 65535 )) || fail 'Invalid port.'
read -r -p 'PostgreSQL database name: ' database
read -r -p 'Existing PostgreSQL backup login: ' role
[[ $database =~ ^[A-Za-z_][A-Za-z0-9_]{0,62}$ && $role =~ ^[A-Za-z_][A-Za-z0-9_]{0,62}$ ]] || fail 'Expected simple database and login names.'
read -r -s -p 'Password for that login (hidden): ' password
printf '\n'
[[ -n $password && $password != *$'\r'* ]] || fail 'A valid password is required.'

tmp=$(mktemp -d /run/osonmarket-admin-backup.XXXXXXXX)
trap 'rm -f -- "$tmp/pgpass" "$tmp/passphrase"; rmdir -- "$tmp"' EXIT
escaped=${password//\\/\\\\}
escaped=${escaped//:/\\:}
builtin printf '%s:%s:%s:%s:%s\n' "$host" "$port" "$database" "$role" "$escaped" > "$tmp/pgpass"
unset password escaped
chown "0:$gid" "$tmp"
chmod 0710 "$tmp"
chown "$uid:$gid" "$tmp/pgpass"
version=$(runuser -u "$account" -- env -i PATH=/usr/bin:/bin PGPASSFILE="$tmp/pgpass" PGCONNECT_TIMEOUT=5 PGSSLMODE=prefer \
  psql -XAtw -h "$host" -p "$port" -U "$role" -d "$database" -v ON_ERROR_STOP=1 -c 'show server_version_num')
[[ $version =~ ^16[0-9]{4}$ ]] || fail 'Expected PostgreSQL server major version 16.'
[[ $(pg_dump --version) =~ PostgreSQL\)\ 16\. && $(pg_restore --version) =~ PostgreSQL\)\ 16\. ]] || fail 'Expected PostgreSQL client major version 16.'
capabilities=$(runuser -u "$account" -- env -i PATH=/usr/bin:/bin PGPASSFILE="$tmp/pgpass" PGCONNECT_TIMEOUT=5 \
  psql -XAtw -h "$host" -p "$port" -U "$role" -d "$database" -v ON_ERROR_STOP=1 -c "
    SELECT NOT (rolsuper OR rolcreatedb OR rolcreaterole OR rolreplication)
      AND NOT pg_has_role(datdba, 'MEMBER')
    FROM pg_roles JOIN pg_database ON datname=current_database()
    WHERE rolname=current_user")
[[ $capabilities == t ]] || fail 'Use a dedicated backup login with read access and without database ownership or elevated administration privileges.'
openssl rand -hex 32 > "$tmp/passphrase"

install -d -m 0755 -o root -g root "$scripts"
install -d -m 0700 -o "$uid" -g "$gid" "$state" "$state/.gnupg"
[[ -d $config ]] || install -d -m 0755 -o root -g root "$config"
install -d -m 0710 -o root -g "$gid" "$secrets"
[[ -d $dropin ]] || install -d -m 0755 -o root -g root "$dropin"
for name in common.sh backup.sh admin-operation.sh; do
  install -m 0644 -o root -g root "$source_dir/$name" "$scripts/$name"
done
install -m 0400 -o "$uid" -g "$gid" "$tmp/passphrase" "$passfile"
install -m 0600 -o "$uid" -g "$gid" "$tmp/pgpass" "$pgpass"
cat > "$envfile" <<EOF
APP_BACKUP_ADMIN_SCRIPT=$scripts/admin-operation.sh
APP_BACKUP_ADMIN_WORKER_ENABLED=true
APP_BACKUP_ADMIN_APPLY_ROTATION=false
OSON_BACKUP_DIR=$state
GNUPGHOME=$state/.gnupg
OSON_BACKUP_PASSPHRASE=$passfile
PGPASSFILE=$pgpass
PGHOST=$host
PGPORT=$port
PGDATABASE=$database
PGUSER=$role
EOF
cat > "$dropin/40-admin-backup.conf" <<EOF
[Service]
EnvironmentFile=$envfile
EOF
chmod 0644 "$dropin/40-admin-backup.conf"
runuser -u "$account" -- test -r "$passfile"
runuser -u "$account" -- test -r "$pgpass"
runuser -u "$account" -- test -w "$state"
printf '%s\n' 'Files staged. Review ledger, existing schedules and the service sandbox before authorizing activation.'
