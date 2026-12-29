#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
root_dir="$PWD"
export DB_HOST=127.0.0.1 DB_PORT="${FARM_DB_PORT:-55432}" DB_NAME=broilers DB_USER=broilers DB_PASSWORD=local-demo
export SENSOR_PORT="${SENSOR_PORT:-8000}" SERVER_ADDRESS=127.0.0.1 SERVER_PORT="${SERVER_PORT:-8080}"
export SENSORS_URL="ws://127.0.0.1:${SENSOR_PORT}/ws"
docker compose up -d --wait db
python_bin="$root_dir/metric-processer/venv/bin/python"
if ! "$python_bin" -c 'import fastapi, uvicorn, websockets, yaml' 2>/dev/null; then
    python3 -m venv "$root_dir/metric-processer/venv"
    "$python_bin" -m pip install -r "$root_dir/metric-processer/requirements.txt"
fi
cd main-backend
./gradlew migrateDb bootJar
"$python_bin" "$root_dir/metric-processer/main.py" &
sensor_pid=$!
java -jar build/libs/prac-0.0.1-SNAPSHOT.jar &
web_pid=$!
trap 'kill "$web_pid" "$sensor_pid" 2>/dev/null || true' EXIT
trap 'exit 130' INT TERM
wait -n "$sensor_pid" "$web_pid"
