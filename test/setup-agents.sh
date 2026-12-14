#!/usr/bin/env bash
# One-time: creates the three QA agents in Paperclip (claude_local adapter) from paperclip/agents/*.md.
# Needs PAPERCLIP_API_KEY + PAPERCLIP_COMPANY_ID in test/.env. Prints the agent ids for test/.env.
set -euo pipefail
cd "$(dirname "$0")"
set -a; source .env; set +a

API="http://localhost:${PAPERCLIP_PORT:-3100}/api"
MODEL="${AGENT_MODEL:-claude-opus-5-5}"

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
