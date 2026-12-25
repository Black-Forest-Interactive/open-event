#!/usr/bin/env bash
# E2E QA run per suite: Playwright (apps x viewports, screenshots) -> Paperclip agents A+B (parallel) -> agent C.
#   ./run-test.sh portal                         portal-app + external-app, full run
#   ./run-test.sh backoffice                     admin-app, full run
#   ./run-test.sh all                            both suites one after another (separate runs)
#   ./run-test.sh <suite> --no-agents            only Playwright + screenshots
#   ./run-test.sh <suite> --agents-only <RUN_ID> re-run the agents on an existing run
set -euo pipefail
cd "$(dirname "$0")"
[[ -f .env ]] || { echo "test/.env fehlt (siehe .env.example)"; exit 1; }
set -a; source .env; set +a

SUITE="${1:-}"
shift || true
case "$SUITE" in
  portal) APPS=portal,external; SUITE_LABEL="Portal (portal-app + external-app)" ;;
  backoffice) APPS=admin; SUITE_LABEL="Backoffice (admin-app)" ;;
  all) for s in portal backoffice; do "$0" "$s" "$@"; done; exit 0 ;;
  *) echo "Aufruf: $0 <portal|backoffice|all> [--no-agents | --agents-only <RUN_ID>]"; exit 1 ;;
esac
export APPS

COMPOSE="podman-compose -f podman-compose.yml"
API="http://localhost:${PAPERCLIP_PORT:-3100}/api"
TIMEOUT_MIN="${AGENT_TIMEOUT_MIN:-60}"
MODE=full
RUN_ID="$SUITE-$(date +%Y%m%d-%H%M%S)"
case "${1:-}" in
  --no-agents) MODE=tests ;;
  --agents-only) MODE=agents; RUN_ID="${2:?RUN_ID fehlt}" ;;
esac
export RUN_ID
mkdir -p "artifacts/$RUN_ID" "reports/$RUN_ID"
# Agents run as uid 1000 (node) inside the rootless container, which is not our host user
chmod 777 "reports/$RUN_ID"

# ---------- 1. Playwright ----------
if [[ $MODE != agents ]]; then
  echo "▶ Playwright-Lauf $RUN_ID – $SUITE_LABEL"
  $COMPOSE run --rm playwright || echo "⚠ Tests mit Fehlern beendet (wird von den Agenten ausgewertet)"
  echo "  Galerie: $(pwd)/artifacts/$RUN_ID/screenshots/index.html"
  echo "  Report:  $(pwd)/artifacts/$RUN_ID/html-report/index.html"
  [[ $MODE == tests ]] && exit 0
fi

# ---------- 2. Paperclip ----------
# Compact summary of report.json/manifest.json for the agents (small local models cannot read the big JSON files)
node paperclip/tools/summarize-run.mjs "artifacts/$RUN_ID" || echo "⚠ summary.md konnte nicht erzeugt werden"
: "${PAPERCLIP_API_KEY:?}" "${PAPERCLIP_COMPANY_ID:?}" "${AGENT_REVIEWER_ID:?}" "${AGENT_VISUAL_ID:?}" "${AGENT_PROMPTS_ID:?}"
$COMPOSE up -d paperclip >/dev/null
for _ in $(seq 60); do curl -fsS "http://localhost:${PAPERCLIP_PORT:-3100}/" >/dev/null 2>&1 && break; sleep 2; done

api() { curl -fsS -H "Authorization: Bearer $PAPERCLIP_API_KEY" -H 'Content-Type: application/json' "$@"; }

create_issue() { # title description [assignee] [parentId]
  jq -n --arg t "$1" --arg d "$2" --arg a "${3:-}" --arg p "${4:-}" \
    '{title:$t, description:$d, status:"todo", priority:"high"}
     + (if $a != "" then {assigneeAgentId:$a} else {} end)
     + (if $p != "" then {parentId:$p} else {} end)' |
  api -X POST "$API/companies/$PAPERCLIP_COMPANY_ID/issues" -d @- | jq -r '.id'
}

wait_done() { # issueId expected-output-file...
  # Done when the issue is `done` OR all expected report files exist and are stable.
  # (Agents may be unable to close their own issue: paperclipai/paperclip#13806)
  local id=$1; shift
  local deadline=$(( $(date +%s) + TIMEOUT_MIN * 60 ))
  while :; do
    status=$(api "$API/issues/$id" | jq -r '.status' || echo unknown)
    case $status in
      done) echo "  ✔ $id erledigt"; return 0 ;;
      cancelled) echo "  ✖ $id: $status"; return 1 ;;
    esac
    local all=1
    for f in "$@"; do [[ -s $f ]] && (( $(date +%s) - $(stat -c %Y "$f") > 60 )) || all=0; done
    (( all )) && { echo "  ✔ $id: Report(s) liegen vor (Status: $status)"; return 0; }
    (( $(date +%s) > deadline )) && { echo "  ✖ Timeout bei $id ($status)"; return 1; }
    sleep 15
  done
}

CTX="RUN_ID=$RUN_ID
Suite: $SUITE_LABEL – nur diese App(s) wurden getestet, Befunde und Prompts nur dafür.
Artefakte: /test/artifacts/$RUN_ID (summary.md zuerst lesen, report.json, manifest.json, layout-findings.json, screenshots/)
Reports schreiben nach: /test/reports/$RUN_ID/
Quellcode (read-only): /workspace"

echo "▶ Paperclip-Issues für $RUN_ID"
PARENT=$(create_issue "E2E $SUITE_LABEL – $RUN_ID" "$CTX")
A=$(create_issue "[$RUN_ID] Testergebnisse prüfen" "$CTX
Ausgabe: review.md" "$AGENT_REVIEWER_ID" "$PARENT")
B=$(create_issue "[$RUN_ID] Darstellung über alle Auflösungen prüfen" "$CTX
Ausgabe: visual-findings.md" "$AGENT_VISUAL_ID" "$PARENT")
echo "  A=$A  B=$B  (UI: http://localhost:${PAPERCLIP_PORT:-3100})"
R="reports/$RUN_ID"
wait_done "$A" "$R/review.md" &
wait_done "$B" "$R/visual-findings.md" &
wait || true

C=$(create_issue "[$RUN_ID] Umsetzungs-Prompts erzeugen" "$CTX
Eingaben: /test/reports/$RUN_ID/review.md, /test/reports/$RUN_ID/visual-findings.md
Ausgabe: prompts.md, design-prompts.md" "$AGENT_PROMPTS_ID" "$PARENT")
echo "  C=$C"
wait_done "$C" "$R/prompts.md" "$R/design-prompts.md" || true

echo
echo "■ Fertig: $RUN_ID"
for f in review.md visual-findings.md prompts.md design-prompts.md; do
  p="$(pwd)/reports/$RUN_ID/$f"; [[ -f $p ]] && echo "  $p" || echo "  (fehlt) $p"
done
echo "  Screenshots: $(pwd)/artifacts/$RUN_ID/screenshots/index.html"
