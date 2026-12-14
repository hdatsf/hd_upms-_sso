#!/usr/bin/env bash
# Full verification: server H2 tests, gateway tests, web (Umi) build.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "==> [1/3] server tests (H2 profile)"
(cd "${ROOT_DIR}/server" && mvn -q test)

echo "==> [2/3] gateway tests"
(cd "${ROOT_DIR}/gateway" && mvn -q test)

echo "==> [3/3] web npm ci + build"
(cd "${ROOT_DIR}/web" && npm ci && npm run build)

echo "==> all checks passed"
