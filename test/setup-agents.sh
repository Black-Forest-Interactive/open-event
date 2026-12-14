#!/usr/bin/env bash
# One-time: creates the three QA agents in Paperclip (claude_local adapter) from paperclip/agents/*.md.
# Needs PAPERCLIP_API_KEY + PAPERCLIP_COMPANY_ID in test/.env. Prints the agent ids for test/.env.
#   ./setup-agents.sh           create the agents
#   ./setup-agents.sh --update  push the current paperclip/agents/*.md to the existing agents (AGENT_*_ID from .env)
set -euo pipefail
cd "$(dirname "$0")"
set -a; source .env; set +a

API="http://localhost:${PAPERCLIP_PORT:-3100}/api"
MODEL="${AGENT_MODEL:-claude-opus-5-5}"

update_instructions() {
  local id=$1 file=$2 base
  # Paperclip rejects blind overwrites: send the current revision as base (null if AGENTS.md does not exist yet)
  base=$(curl -fsS "$API/agents/$id/instructions-bundle/file?path=AGENTS.md" \
              -H "Authorization: Bearer $PAPERCLIP_API_KEY" 2>/dev/null | jq -r '.revision.id // empty' || true)
  jq -n --rawfile content "paperclip/agents/$file" --arg base "$base" \
     '{path: "AGENTS.md", content: $content, baseRevisionId: (if $base == "" then null else $base end)}' |
  curl -fsS -X PUT "$API/agents/$id/instructions-bundle/file" \
       -H "Authorization: Bearer $PAPERCLIP_API_KEY" -H 'Content-Type: application/json' -d @- >/dev/null
  echo "  ✔ $file → $id"
}

if [[ ${1:-} == --update ]]; then
  update_instructions "${AGENT_REVIEWER_ID:?}" result-reviewer.md
  update_instructions "${AGENT_VISUAL_ID:?}" visual-inspector.md
  update_instructions "${AGENT_PROMPTS_ID:?}" prompt-generator.md
  exit 0
fi

create_agent() {
  local name=$1 title=$2 file=$3 capabilities=$4
  jq -n --arg name "$name" --arg title "$title" --arg caps "$capabilities" --arg model "$MODEL" \
        --rawfile instructions "paperclip/agents/$file" '{
      name: $name, role: "general", title: $title, capabilities: $caps,
      adapterType: "claude_local",
      adapterConfig: { model: $model, cwd: "/test", timeoutSec: 3600, graceSec: 30 },
      runtimeConfig: { heartbeat: { enabled: false } },
      instructionsBundle: { files: { "AGENTS.md": $instructions } }
    }' |
  curl -fsS -X POST "$API/companies/$PAPERCLIP_COMPANY_ID/agents" \
       -H "Authorization: Bearer $PAPERCLIP_API_KEY" -H 'Content-Type: application/json' -d @- |
  jq -r '.id // .agent.id'
}

echo "AGENT_REVIEWER_ID=$(create_agent 'Result Reviewer' 'E2E Result Reviewer' result-reviewer.md 'Wertet Playwright-Ergebnisse aus')"
echo "AGENT_VISUAL_ID=$(create_agent 'Visual Inspector' 'Responsive/Visual QA' visual-inspector.md 'Prüft Screenshots über alle Viewports')"
echo "AGENT_PROMPTS_ID=$(create_agent 'Prompt Generator' 'Fix-Prompt Writer' prompt-generator.md 'Erzeugt Claude-Code- und Claude-Design-Prompts')"
echo "→ diese drei Zeilen in test/.env übernehmen"
