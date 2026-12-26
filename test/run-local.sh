#!/usr/bin/env bash
# Runs the E2E tests against a complete local stack (Postgres, OpenSearch, Keycloak, Mailpit, backend, frontends).
#   ./run-local.sh                    build, start with empty data, run the tests (portal, external, admin)
#   ./run-local.sh test               only run the tests against the running stack
#   ./run-local.sh up [--no-build]    build and start with empty data, no tests
#   ./run-local.sh down               stop the stack and delete its data
# Filter: APPS=portal VIEWPORTS=desktop-fhd WORKERS=4 ./run-local.sh
# test/.env (dev system) is deliberately not read.
set -euo pipefail
cd "$(dirname "$0")"

COMPOSE="podman-compose -p open-event-local -f podman-compose.local.yml"
LOGS="$(mktemp -d)"

build() {
  echo "▶ Backend-Image und Frontends bauen (Logs: $LOGS)"
  export JAVA_HOME="${JAVA_HOME:-$HOME/.sdkman/candidates/java/current}"
  (cd ../backend && ./gradlew -q jibDockerBuild -Djib.to.image=localhost/open-event-backend:e2e -Djib.to.tags=e2e -Djib.dockerClient.executable="$(command -v podman)") >"$LOGS/backend.log" 2>&1 &
  local backend=$!
  (cd ../frontend && export NX_DAEMON=false &&
    npx nx run-many -t build -p portal-app admin-app --configuration=local --outputPath='dist/local/{projectName}' &&
    npx nx build external-app --configuration=local --base-href /external/ --outputPath=dist/local/external-app) >"$LOGS/frontend.log" 2>&1 &
  local frontend=$!
  wait $backend || { tail -40 "$LOGS/backend.log"; exit 1; }
  wait $frontend || { tail -40 "$LOGS/frontend.log"; exit 1; }
}

wait_for() { # name service url
  local container="open-event-local_$2_1"
  for _ in $(seq 90); do
    curl -fsS -o /dev/null "$3" 2>/dev/null && { echo "  ✔ $1"; return; }
    [[ "$(podman inspect -f '{{.State.Status}}' "$container" 2>/dev/null)" != exited ]] || break
    sleep 2
  done
  echo "  ✖ $1 antwortet nicht ($3)"; podman logs --tail 60 "$container" 2>&1 | cut -c1-300; exit 1
}

down() { $COMPOSE down -v >/dev/null 2>&1 || true; }

up() {
  echo "▶ Stack starten (leere Daten)"
  down
  for port in 5433 8026 8081 8090 8091 8092 9201; do
    ! ss -ltnH "sport = :$port" | grep -q . || { echo "Port $port ist belegt"; exit 1; }
  done
  $COMPOSE up -d postgres opensearch mailpit keycloak >"$LOGS/up.log" 2>&1
  wait_for OpenSearch opensearch http://localhost:9201/_cluster/health
  wait_for Keycloak keycloak http://localhost:8081/realms/open-church
  $COMPOSE up -d open-event-backend-service >>"$LOGS/up.log" 2>&1
  wait_for Backend open-event-backend-service http://localhost:8092/health
  $COMPOSE up -d portal admin >>"$LOGS/up.log" 2>&1
  wait_for Portal portal http://localhost:8090/health
  wait_for Backoffice admin http://localhost:8091/health
  python3 local/seed.py
  echo "  Portal      http://localhost:8090   (testuser, visitoruser)"
  echo "  Backoffice  http://localhost:8091   (adminuser)"
  echo "  Mailpit     http://localhost:8026"
  echo "  Passwort jeweils wie der Benutzername"
}

run_tests() {
  export RUN_ID="local-$(date +%Y%m%d-%H%M%S)"
  mkdir -p "artifacts/$RUN_ID"
  echo "▶ Playwright-Lauf $RUN_ID"
  local status=0
  $COMPOSE run --rm --no-deps playwright || status=$?
  echo "  Galerie: $(pwd)/artifacts/$RUN_ID/screenshots/index.html"
  echo "  Report:  $(pwd)/artifacts/$RUN_ID/html-report/index.html"
  return $status
}

case "${1:-all}" in
  all) build; up; run_tests ;;
  up) [[ "${2:-}" == --no-build ]] || build; up ;;
  test) run_tests ;;
  down) down ;;
  *) sed -n '2,8p' "$0"; exit 1 ;;
esac
