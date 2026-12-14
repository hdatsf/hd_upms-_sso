#!/usr/bin/env bash
# Start server + gateway. Gateway (7000) is the single entry: it serves web/dist and /api.
# WEB_DEV=1 additionally starts the Umi dev server on 8000 (hot reload, development only).
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PIDS=()

cleanup() {
  for pid in "${PIDS[@]:-}"; do
    if [[ -n "${pid}" ]] && kill -0 "${pid}" 2>/dev/null; then
      kill "${pid}" 2>/dev/null || true
    fi
  done
}
trap cleanup EXIT INT TERM

echo "[dev] root: ${ROOT_DIR}"

if [[ ! -d "${ROOT_DIR}/web/node_modules" ]]; then
  echo "[dev] web/node_modules missing, running npm ci"
  (cd "${ROOT_DIR}/web" && npm ci)
fi
if [[ ! -d "${ROOT_DIR}/web/dist" || "${REBUILD_WEB:-0}" == "1" ]]; then
  echo "[dev] building web (dist served by gateway)"
  (cd "${ROOT_DIR}/web" && npm run build)
fi

(cd "${ROOT_DIR}/server" && exec mvn -q spring-boot:run) &
PIDS+=("$!")

(cd "${ROOT_DIR}/gateway" && exec mvn -q spring-boot:run) &
PIDS+=("$!")

if [[ "${WEB_DEV:-0}" == "1" ]]; then
  (cd "${ROOT_DIR}/web" && exec npm run dev) &
  PIDS+=("$!")
fi

echo "[dev] server  -> http://localhost:${SERVER_PORT:-7001}"
echo "[dev] gateway -> http://localhost:${GATEWAY_PORT:-7000}  (single entry: pages + /api)"
if [[ "${WEB_DEV:-0}" == "1" ]]; then
  echo "[dev] web dev -> http://localhost:${PORT:-${WEB_PORT:-8000}}  (hot reload, optional)"
fi
echo "[dev] press Ctrl+C to stop all processes"

wait
