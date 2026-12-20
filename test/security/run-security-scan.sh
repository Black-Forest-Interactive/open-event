#!/usr/bin/env bash
# Security scan of the test system with ZAP, nuclei and a role check.
#   ./run-security-scan.sh baseline                 passive + known misconfigurations, no login, no attacks on the API
#   ./run-security-scan.sh authz                    role check over all operations of the OpenAPI spec
#   ./run-security-scan.sh api [--allow-writes]     active scan of the API (injection, traversal, XSS, ...) as logged in user
#   ./run-security-scan.sh all [--allow-writes]
set -euo pipefail
cd "$(dirname "$0")"
[[ -f ../.env ]] || { echo "✖ test/.env fehlt"; exit 1; }
set -a; source ../.env; set +a

MODE="${1:-}"; WRITES=""
[[ "$MODE" =~ ^(baseline|authz|api|all)$ ]] || { sed -n '2,6s/^# \{0,1\}//p' "$0"; exit 1; }
case "${2:-}" in
  "") ;;
  --allow-writes)
    [[ "${SECURITY_SIDE_EFFECTS_OFF:-0}" == 1 ]] || {
      echo "✖ --allow-writes legt massenhaft Daten an und löst Mails und Telegram-Nachrichten aus."
      echo "  Erst mail.enabled und telegram.enabled auf dem Testsystem abschalten, dann SECURITY_SIDE_EFFECTS_OFF=1 setzen."; exit 1; }
    WRITES=--allow-writes ;;
  *) echo "✖ Unbekannte Option: $2"; exit 1 ;;
esac

ZAP_IMAGE="${ZAP_IMAGE:-ghcr.io/zaproxy/zaproxy:stable}"
NUCLEI_IMAGE="${NUCLEI_IMAGE:-docker.io/projectdiscovery/nuclei:latest}"
PROXY_PORT="${SECURITY_PROXY_PORT:-8899}"
PROXY="http://127.0.0.1:$PROXY_PORT"
RATE="${SECURITY_RATE:-15}"
export SCAN_MINUTES="${SECURITY_SCAN_MINUTES:-60}"
PORTAL_URL="${PORTAL_URL%/}"; ADMIN_URL="${ADMIN_URL%/}"

if [[ $MODE != baseline && -z "${OPENAPI_FILE:-}" ]]; then
  OPENAPI_FILE=$(find ../../backend/build/generated/ksp ../../backend/build/resources ../../backend/build/kspCaches -path '*META-INF/swagger/*.yml' -printf '%T@ %p\n' 2>/dev/null | sort -rn | head -1 | cut -d' ' -f2- || true)
  [[ -n "$OPENAPI_FILE" ]] || { echo "✖ Keine OpenAPI-Datei gefunden. Erst das Backend bauen (./gradlew clean classes) oder OPENAPI_FILE setzen."; exit 1; }
fi
export OPENAPI_FILE="${OPENAPI_FILE:-}"
python3 -c 'import yaml' 2>/dev/null || { echo "✖ PyYAML fehlt (python3-yaml)"; exit 1; }
# an incremental build writes a spec that only contains the changed controllers - the checks would pass without testing anything
[[ $MODE == baseline ]] || python3 -c 'import scanlib; scanlib.check_spec_complete()'
# refuse every target that is not explicitly allowed, before anything is sent
python3 -c 'import sys; from scanlib import check_target; [check_target(u) for u in sys.argv[1:]]' "$PORTAL_URL" "$ADMIN_URL"

OUT="$(cd .. && pwd)/reports/security-$(date +%Y%m%d-%H%M%S)"
mkdir -p "$OUT"; chmod 777 "$OUT"   # ZAP runs as another uid inside the rootless container
FAILED=(); PROXY_PID=""
stop_proxy() { [[ -z "$PROXY_PID" ]] || { kill "$PROXY_PID" 2>/dev/null || true; wait "$PROXY_PID" 2>/dev/null || true; PROXY_PID=""; }; }
trap stop_proxy EXIT

step() { local label=$1; shift; echo "▶ $label"; "$@" || FAILED+=("$label"); }

zap() { # plan url report spec
  # ZAP replaces variables only in text parameters, not in numbers
  SCAN_URL="$2" REPORT="$3" SPEC="${4:-}" envsubst '$SCAN_URL $REPORT $SPEC $SCAN_MINUTES' <"zap/$1.yaml" >"$OUT/$3.plan.yaml"
  podman run --rm --network host -v "$OUT:/zap/wrk:rw" "$ZAP_IMAGE" \
    zap.sh -cmd -port 8898 -autorun "/zap/wrk/$3.plan.yaml" >"$OUT/$3.log" 2>&1 \
    || { echo "  ✖ ZAP: siehe $OUT/$3.log"; return 1; }
}

# -ni: no callbacks to the public interactsh servers, nothing about the target leaves this machine
nuclei() { # report args...
  local report=$1; shift
  podman run --rm --network host -v open-event-nuclei:/root -v "$OUT:/out" -v "$PWD/nuclei:/templates:ro" "$NUCLEI_IMAGE" \
    -ni -nc -duc -rl "$RATE" -c 5 -or -ot -jle "/out/$report.jsonl" "$@" >"$OUT/$report.txt" 2>"$OUT/$report.log" \
    || { echo "  ✖ nuclei: siehe $OUT/$report.log"; return 1; }
}

run_baseline() {
  step "ZAP Baseline Portal" zap baseline "$PORTAL_URL" zap-baseline-portal
  step "ZAP Baseline Backoffice" zap baseline "$ADMIN_URL" zap-baseline-admin
  step "nuclei: eigene Prüfungen" nuclei nuclei-open-event -u "$PORTAL_URL" -u "$ADMIN_URL" -t /templates
  step "nuclei: bekannte Fehlkonfigurationen" nuclei nuclei-misconfig -u "$PORTAL_URL" -u "$ADMIN_URL" \
    -tags misconfig,exposure,config,nginx,keycloak,swagger -etags dos,intrusive,bruteforce,fuzz
}

run_authz() {
  echo "▶ Rollenprüfung"
  python3 authz_check.py --out "$OUT/authz.md" || FAILED+=("Rollenprüfung")
}

run_api() { # role
  echo "▶ API-Scan als $1"
  python3 auth_proxy.py --role "$1" --port "$PROXY_PORT" $WRITES >"$OUT/proxy-$1.log" 2>&1 &
  PROXY_PID=$!
  for _ in $(seq 60); do
    grep -q '^ready' "$OUT/proxy-$1.log" && break
    kill -0 "$PROXY_PID" 2>/dev/null || { cat "$OUT/proxy-$1.log"; PROXY_PID=""; FAILED+=("Proxy $1"); return 0; }
    sleep 1
  done
  python3 prepare_spec.py --role "$1" --proxy "$PROXY" --out "$OUT/openapi-$1.yaml"
  step "ZAP aktiv ($1)" zap api "$PROXY" "zap-api-$1" "openapi-$1.yaml"
  step "nuclei DAST ($1)" nuclei "nuclei-dast-$1" -dast -im openapi -l "/out/openapi-$1.yaml" -sfv
  stop_proxy
}

if [[ $MODE != authz ]]; then
  podman run --rm -v open-event-nuclei:/root "$NUCLEI_IMAGE" -update-templates >/dev/null 2>&1 || echo "  ⚠ nuclei-Templates nicht aktualisiert"
fi
if [[ $MODE == baseline || $MODE == all ]]; then run_baseline; fi
if [[ $MODE == authz || $MODE == all ]]; then run_authz; fi
if [[ $MODE == api || $MODE == all ]]; then
  run_api member
  if [[ -n "${ADMIN_TEST_USER:-}" ]]; then run_api admin; else echo "⚠ ADMIN_TEST_USER nicht gesetzt – Backoffice-API wird nicht gescannt"; fi
fi

python3 summary.py "$OUT"
echo "■ Reports: $OUT"
(( ${#FAILED[@]} == 0 )) || { printf '✖ Auffällig oder fehlgeschlagen: %s\n' "${FAILED[@]}"; exit 1; }
