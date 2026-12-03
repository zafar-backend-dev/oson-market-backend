#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
scripts=$(cd -- "$(dirname -- "$0")" && pwd -P)
root=$(mktemp -d)
cleanup() {
  local result=$?
  if [[ -f $root/nginx.pid ]]; then nginx -p "$root/" -c "$root/nginx.conf" -s quit || result=1; fi
  rm -f -- "$root/netrc" "$root/monitor.htpasswd"
  printf 'MONITOR_EVIDENCE=%s\n' "$root"
  exit "$result"
}
trap cleanup EXIT
job=11111111111111111111111111111111
mkdir "$root/status" "$root/switch"
printf 'RESTORING_CANDIDATE\n' > "$root/status/$job"
cp "$scripts/recovery-monitor.html" "$root/"
password=$(openssl rand -hex 16)
hash=$(printf '%s\n' "$password" | openssl passwd -6 -stdin)
printf 'audit:%s\n' "$hash" > "$root/monitor.htpasswd"
printf 'machine localhost login audit password %s\n' "$password" > "$root/netrc"
unset password hash
sed -e "s|/etc/osonmarket/recovery-monitor.htpasswd|$root/monitor.htpasswd|g" \
    -e "s|/opt/osonmarket/backup/recovery-monitor.html|$root/recovery-monitor.html|g" \
    -e "s|/var/lib/osonmarket-recovery/status/|$root/status/|g" \
    -e "s|/var/lib/osonmarket-recovery-switch-status/|$root/switch/|g" \
    "$scripts/recovery-monitor.nginx.conf" > "$root/monitor.conf"
for config in recovery-maintenance recovery-maintenance-gate; do
  sed "s|/var/lib/osonmarket-recovery/status/maintenance|$root/status/maintenance|g" \
    "$scripts/$config.nginx.conf" > "$root/$config.conf"
done
cat > "$root/nginx.conf" <<EOF
pid $root/nginx.pid;
error_log $root/error.log;
events {}
http {
    access_log $root/access.log;
    client_body_temp_path $root/client;
    proxy_temp_path $root/proxy;
    fastcgi_temp_path $root/fastcgi;
    uwsgi_temp_path $root/uwsgi;
    scgi_temp_path $root/scgi;
    server {
        listen unix:$root/nginx.sock;
        include $root/monitor.conf;
        include $root/recovery-maintenance.conf;
        location = /api/checkout-fixture {
            include $root/recovery-maintenance-gate.conf;
            return 204;
        }
    }
}
EOF
nginx -p "$root/" -c "$root/nginx.conf"
get() { curl --noproxy '*' --silent --show-error --max-time 5 --unix-socket "$root/nginx.sock" "$@"; }
monitor=http://localhost/recovery-monitor/
if [[ $(get --output /dev/null --write-out '%{http_code}' "$monitor") == 401 &&
      $(get --output /dev/null --write-out '%{http_code}' "${monitor}status/$job") == 401 ]]; then
  echo 'RESULT 10 PASSED'
else
  echo 'RESULT 10 FAILED'
fi
if get --fail --netrc-file "$root/netrc" "$monitor" > "$root/page.html" &&
   grep -q 'RESTORING_CANDIDATE' "$root/page.html" &&
   [[ $(get --fail --netrc-file "$root/netrc" "${monitor}status/$job") == RESTORING_CANDIDATE ]]; then
  echo 'RESULT 09 PASSED'
else
  echo 'RESULT 09 FAILED'
fi
status_url=http://localhost/recovery-maintenance
checkout_url=http://localhost/api/checkout-fixture
checkout_code() {
  get --request POST --output /dev/null --write-out '%{http_code}' "$checkout_url"
}
check_maintenance() {
  [[ $(get --fail "$status_url") == '{"active":false}' && $(checkout_code) == 204 ]] || return 1
  touch -- "$root/status/maintenance" || return
  [[ $(get --fail "$status_url") == '{"active":true}' && $(checkout_code) == 503 ]] || return 1
  rm -- "$root/status/maintenance" || return
  [[ $(get --fail "$status_url") == '{"active":false}' && $(checkout_code) == 204 ]]
}
if check_maintenance; then echo 'RESULT 08 PASSED'; else echo 'RESULT 08 FAILED'; fi
