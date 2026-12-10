#!/usr/bin/env bash
# Teste de fumaça do docker compose (ADR 0016), rodado no CI depois do
# `docker compose up -d --wait`. Usa a API como um cliente usaria e confere
# que os eventos chegam ao histórico pelo Kafka. Só dados fictícios.
set -euo pipefail

BASE="${BASE_URL:-http://localhost:8080}"
SUFFIX="$(date +%s)$RANDOM"

post() {
  curl -sS -f -X POST "$BASE$1" -H 'Content-Type: application/json' -d "$2"
}

history_count() {
  docker compose exec -T postgres psql -U people -d people -tA \
    -c "SELECT count(*) FROM employee_events WHERE employee_id = '$1' AND new_status = '$2'"
}

wait_history() {
  for _ in $(seq 1 30); do
    if [ "$(history_count "$1" "$2")" = "1" ]; then
      echo "ok: histórico com $2"
      return 0
    fi
    sleep 1
  done
  echo "falhou: histórico sem $2 depois de 30 s" >&2
  exit 1
}

curl -sS -f "$BASE/actuator/health" | jq -e '.status == "UP"' > /dev/null
echo "ok: health UP"

department=$(post /api/v1/departments \
  "{\"name\":\"Smoke $SUFFIX\",\"costCenterCode\":\"SMK$SUFFIX\"}" | jq -r .id)
position=$(post /api/v1/positions \
  "{\"title\":\"Smoke $SUFFIX\",\"level\":\"JUNIOR\"}" | jq -r .id)
employee=$(post /api/v1/employees \
  "{\"name\":\"Pessoa Smoke\",\"email\":\"smoke-$SUFFIX@example.com\",\"departmentId\":\"$department\",\"positionId\":\"$position\"}" \
  | jq -r .id)
echo "ok: departamento, cargo e colaborador criados"

wait_history "$employee" ACTIVE

curl -sS -f -X DELETE "$BASE/api/v1/employees/$employee"
wait_history "$employee" INACTIVE
