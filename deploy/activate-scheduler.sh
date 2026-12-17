#!/bin/sh
# Run on CT 102 after the public origin is serving the blue-green proxy.
set -eu
dir=/opt/narackrock/api
exec 9>"$dir/deploy.lock"
flock -x 9
exec 8>/opt/narackrock/release.lock
flock -x 8

slot=$(sed -n '1s/^# active: //p' "$dir/proxy/nginx.conf")
case "$slot" in blue|green) ;; *) exit 1 ;; esac
headers=$(curl -fsS --max-time 8 -D - -o /dev/null "https://api.narackrock.com/actuator/health/readiness?origin=$(date +%s)")
printf '%s\n' "$headers" | grep -Fqi "X-Release-Slot: $slot"

legacy=narackrock-api-api-1
if [ "$(docker inspect --format '{{.State.Running}}' "$legacy" 2>/dev/null || true)" = true ]; then
    # Any remaining WebSockets reconnect when the old service shuts down.
    for attempt in 1 2 3 4 5 6 7 8 9 10 11 12; do
        open=$(docker exec "$legacy" awk '$2 ~ /:1F91$/ && $4 == "01" {n++} END {print n+0}' /proc/net/tcp /proc/net/tcp6)
        if [ "$open" = 0 ]; then
            break
        fi
        sleep 5
    done
    docker stop --timeout 120 "$legacy" >/dev/null
fi

printf '%s\n' "$slot" > "$dir/control/scheduler-slot.new"
chmod 0644 "$dir/control/scheduler-slot.new"
mv "$dir/control/scheduler-slot.new" "$dir/control/scheduler-slot"
echo "Scheduled jobs assigned to $slot"
