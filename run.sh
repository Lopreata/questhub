#!/usr/bin/env bash
cd "$(dirname "$0")"
docker compose up -d
pids=()
trap 'kill "${pids[@]}" 2>/dev/null; exit' INT TERM EXIT
(cd usuarios && ./mvnw -q quarkus:dev -Dquarkus.console.enabled=false) & pids+=($!)
(cd missoes && ./mvnw -q quarkus:dev -Dquarkus.console.enabled=false) & pids+=($!)
(cd frontend && python3 -m http.server 3000) & pids+=($!)
wait
