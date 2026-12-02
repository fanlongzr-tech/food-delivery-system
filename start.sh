#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

RESET=0
PROD=0
for arg in "$@"; do
  case "$arg" in
    --reset) RESET=1 ;;
    --prod) PROD=1 ;;
  esac
done

echo "============================================"
echo " Food Delivery System - one-click start"
echo "============================================"

command -v java >/dev/null 2>&1 || { echo "[ERROR] JDK 21 is required (java not found)."; exit 1; }
command -v npm >/dev/null 2>&1 || { echo "[ERROR] Node.js 22+ / npm is required."; exit 1; }

if [ ! -f .env ]; then
  cp .env.example .env
  echo "[ERROR] .env was created from .env.example."
  echo "        Set DB_PASSWORD and JWT_SECRET (at least 32 characters), then run ./start.sh again."
  exit 1
fi

set -a
# shellcheck disable=SC1091
. ./.env
set +a
APP_PORT="${SERVER_PORT:-8080}"

mysql_up() {
  if command -v nc >/dev/null 2>&1; then
    nc -z 127.0.0.1 3306 >/dev/null 2>&1
  else
    (echo > /dev/tcp/127.0.0.1/3306) >/dev/null 2>&1
  fi
}

if ! mysql_up; then
  echo "[1/5] MySQL is not listening on 3306. Trying to start it..."
  if [ -n "${MYSQL_HOME:-}" ] && [ -x "$MYSQL_HOME/start-mysql.sh" ]; then
    "$MYSQL_HOME/start-mysql.sh"
  elif command -v mysql.server >/dev/null 2>&1; then
    mysql.server start
  else
    echo "[ERROR] Start MySQL manually (port 3306), then run ./start.sh again."
    exit 1
  fi
fi

for _ in $(seq 1 20); do
  mysql_up && break
  sleep 1
done
if ! mysql_up; then
  echo "[ERROR] MySQL did not start within 20 seconds."
  exit 1
fi
echo "[ok] MySQL is listening on 3306"

if [ ! -d frontend/node_modules ]; then
  echo "[1/5] Installing frontend dependencies..."
  (cd frontend && npm install --no-audit --no-fund)
fi

chmod +x backend/mvnw 2>/dev/null || true
mkdir -p .run

if [ "$RESET" = "1" ]; then
  echo "WARNING: --reset will DROP every table in food_delivery_db and re-run 01 -> 03 -> 02."
  read -r -p "Type Y to continue: " CONFIRM
  if [ "$CONFIRM" != "Y" ] && [ "$CONFIRM" != "y" ]; then
    echo "Reset cancelled."
    exit 0
  fi
  echo "[2/5] Resetting the database..."
  (cd backend && ./mvnw -q spring-boot:run -Dspring-boot.run.profiles=dbinit \
    -Dspring-boot.run.arguments=--app.dbinit.force=true)
  printf 'initialized\n' > .db-initialized
elif [ ! -f .db-initialized ]; then
  echo "[2/5] Initializing the database (first run, 01 -> 03 -> 02)..."
  if ! (cd backend && ./mvnw -q spring-boot:run -Dspring-boot.run.profiles=dbinit); then
    echo "[ERROR] Database initialization failed or the database is not empty."
    echo "        If the data can be discarded, run: ./start.sh --reset"
    exit 1
  fi
  printf 'initialized\n' > .db-initialized
fi

if [ "$PROD" = "1" ]; then
  echo "[3/5] Building the frontend..."
  (cd frontend && npm run build)
  rm -rf backend/src/main/resources/static
  mkdir -p backend/src/main/resources/static
  cp -R frontend/dist/. backend/src/main/resources/static/

  echo "[4/5] Packaging the backend..."
  (cd backend && ./mvnw -q -DskipTests package)
  echo "[4/5] Starting the single jar on port $APP_PORT..."
  (cd backend && java -jar target/food-delivery-backend.jar > "$ROOT/.run/backend.log" 2>&1) &
  echo $! > .run/backend.pid
  FRONTEND_URL="http://localhost:$APP_PORT"
else
  echo "[3/5] Starting backend (dev profile, port $APP_PORT)..."
  (cd backend && ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev > "$ROOT/.run/backend.log" 2>&1) &
  echo $! > .run/backend.pid

  echo "[4/5] Starting frontend (Vite, port 5173)..."
  (cd frontend && npm run dev > "$ROOT/.run/frontend.log" 2>&1) &
  echo $! > .run/frontend.pid
  FRONTEND_URL="http://localhost:5173"
fi

for _ in $(seq 1 60); do
  if curl -fsS "http://127.0.0.1:$APP_PORT/actuator/health" >/dev/null 2>&1; then
    break
  fi
  sleep 2
done
if ! curl -fsS "http://127.0.0.1:$APP_PORT/actuator/health" >/dev/null 2>&1; then
  echo "[ERROR] Backend did not become ready. See .run/backend.log"
  exit 1
fi
echo "[ok] backend is up"

if [ "$PROD" != "1" ]; then
  for _ in $(seq 1 60); do
    if curl -fsS "http://127.0.0.1:5173/" >/dev/null 2>&1; then
      break
    fi
    sleep 2
  done
  if ! curl -fsS "http://127.0.0.1:5173/" >/dev/null 2>&1; then
    echo "[ERROR] Frontend did not become ready. See .run/frontend.log"
    exit 1
  fi
  echo "[ok] frontend is up"
fi

echo "[5/5] Opening $FRONTEND_URL"
if command -v open >/dev/null 2>&1; then
  open "$FRONTEND_URL"
elif command -v xdg-open >/dev/null 2>&1; then
  xdg-open "$FRONTEND_URL" >/dev/null 2>&1 || true
fi

echo
echo "Running. Logs: .run/backend.log (and .run/frontend.log in dev mode)."
echo "Stop with ./stop.sh"
