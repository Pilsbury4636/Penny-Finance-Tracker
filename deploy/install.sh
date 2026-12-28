#!/bin/bash
# Runs on the server, started by deploy.cmd. The first time it installs everything, later it only updates Penny.
set -euo pipefail
domain=$1
cd "$(dirname "$0")/.."
export DEBIAN_FRONTEND=noninteractive

if ! command -v caddy > /dev/null; then
  # Caddy's own packages, because Ubuntu's version is years old.
  apt-get update -q
  apt-get install -yq curl gpg
  curl -fsSL https://dl.cloudsmith.io/public/caddy/stable/gpg.key | gpg --dearmor --yes -o /usr/share/keyrings/caddy-stable-archive-keyring.gpg
  curl -fsSL https://dl.cloudsmith.io/public/caddy/stable/debian.deb.txt -o /etc/apt/sources.list.d/caddy-stable.list
  apt-get update -q
  apt-get install -yq openjdk-25-jre-headless awscli caddy
fi

id penny > /dev/null 2>&1 || useradd --system --shell /usr/sbin/nologin penny

mkdir -p /opt/penny
install -m 644 penny.jar /opt/penny/penny.jar
install -m 755 deploy/start.sh /opt/penny/start.sh
rm -rf /opt/penny/web
cp -r web /opt/penny/web
chmod -R a+rX /opt/penny
install -m 644 deploy/penny.service /etc/systemd/system/penny.service
sed "s/^DOMAIN/$domain/" deploy/Caddyfile > /etc/caddy/Caddyfile

systemctl daemon-reload
systemctl enable -q penny
systemctl restart penny
systemctl reload-or-restart caddy

echo "Waiting for Penny to start..."
for _ in {1..60}; do
  # 401 means it is up and asking for a login.
  if [ "$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8080/api/users/me)" = 401 ]; then
    echo "Penny is running at https://$domain"
    exit 0
  fi
  sleep 2
done
echo "Penny did not start. The last lines of its log:"
journalctl -u penny -n 40 --no-pager
exit 1
