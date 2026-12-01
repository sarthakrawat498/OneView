#!/usr/bin/env sh
set -eu

command -v java >/dev/null 2>&1 || { echo "Java 21 or newer is required but was not found on PATH."; exit 1; }
command -v node >/dev/null 2>&1 || { echo "Node.js is required but was not found on PATH."; exit 1; }

echo "Installing locked dependencies..."
npm ci --no-audit --no-fund
npm --prefix frontend ci --no-audit --no-fund

echo "Starting API on http://localhost:8079 and UI on http://localhost:5173"
npm run dev:unix

