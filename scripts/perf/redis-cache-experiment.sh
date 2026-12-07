#!/bin/sh
# Compares dashboard summary latency with Redis running and stopped. Needs a running stack, k6, and docker compose.
# Run on a disposable local stack. It stops and restarts the redis container; data volumes are untouched.
set -eu
: "${EMAIL:?}" "${PASSWORD:?}" "${TEAM_ID:?}"
mkdir -p docs/performance/raw
echo "== Redis up";   k6 run --summary-export=docs/performance/raw/dashboard-redis-up.json loadtest/dashboard.js
docker compose stop redis
echo "== Redis down (the API should fall back to the database)"; k6 run --summary-export=docs/performance/raw/dashboard-redis-down.json loadtest/dashboard.js
docker compose start redis
