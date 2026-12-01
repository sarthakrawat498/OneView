@echo off
setlocal

where java >nul 2>&1 || (
  echo Java 21 or newer is required but was not found on PATH.
  exit /b 1
)
where node >nul 2>&1 || (
  echo Node.js is required but was not found on PATH.
  exit /b 1
)

echo Installing locked dependencies...
call npm.cmd ci --no-audit --no-fund || exit /b 1
call npm.cmd --prefix frontend ci --no-audit --no-fund || exit /b 1

echo Starting API on http://localhost:8079 and UI on http://localhost:5173
call npm.cmd run dev

