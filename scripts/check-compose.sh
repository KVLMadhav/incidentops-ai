#!/bin/sh
# Validates compose.yaml with throwaway values. Starts nothing and needs no Docker daemon.
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp); trap 'rm -f "$tmp"' EXIT
sed 's/^\([A-Z_]*\)=$/\1=throwaway-value/' .env.example > "$tmp"
sed -i "s|^JWT_SECRET_BASE64=.*|JWT_SECRET_BASE64=$(head -c 48 /dev/urandom | base64 -w0 2>/dev/null || head -c 48 /dev/urandom | base64)|" "$tmp"
docker compose --env-file "$tmp" config >/dev/null && echo "OK: compose config valid with throwaway env"
if docker compose --env-file /dev/null config >/dev/null 2>&1; then echo "FAIL: compose accepted missing secrets"; exit 1; else echo "OK: compose refuses to start without secrets"; fi
