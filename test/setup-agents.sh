#!/usr/bin/env bash
# One-time: creates the three QA agents in Paperclip from paperclip/agents/*.md.
# Adapter follows the model: "ollama/<name>" -> OpenCode (opencode_local), otherwise Claude Code (claude_local).
# Needs PAPERCLIP_API_KEY + PAPERCLIP_COMPANY_ID in test/.env. Prints the agent ids for test/.env.
#   ./setup-agents.sh           create the agents
#   ./setup-agents.sh --update  push the current paperclip/agents/*.md, adapter and model to the existing agents (AGENT_*_ID from .env)
set -euo pipefail
cd "$(dirname "$0")"
set -a; source .env; set +a

API="http://localhost:${PAPERCLIP_PORT:-3100}/api"
MODEL="${AGENT_MODEL:-claude-opus-5-5}"

adapter_for() { [[ $1 == */* ]] && echo opencode_local || echo claude_local; }

set_adapter() { # id model: switch adapter + model, keeps instructions bundle, cwd and timeouts
  # Paperclip stores Claude agents as paperclip_runner (provider acpx). OpenCode runs on the direct ("legacy")
  # opencode_local adapter, which applies PAPERCLIP_OPENCODE_PROVIDERS (the Ollama provider) from podman-compose.yml.
  local id=$1 model=$2 current
  current=$(curl -fsS "$API/agents/$id" -H "Authorization: Bearer $PAPERCLIP_API_KEY")
  jq --arg type "$(adapter_for "$model")" --arg model "$model" '
     (.adapterConfig // {}) as $c |
     {adapterType: $type, replaceAdapterConfig: true,
      runner: (if $type == "opencode_local" then "legacy" else "paperclip" end),
      adapterConfig: ({model: $model, cwd: "/test", timeoutSec: 3600, graceSec: 30}
        + (if $type == "opencode_local" then {dangerouslySkipPermissions: true} else {} end)
        + ($c | with_entries(select(.key | startswith("instructions"))))),
      # OpenCode/Ollama needs no AI connection: park the Claude subscription binding, restore it when switching back
      runtimeConfig: (.runtimeConfig // {} | if $type == "opencode_local"
        then (if .aiConnection then del(.aiConnection) + {claudeAiConnection: .aiConnection} else . end)
        else (if .claudeAiConnection then del(.claudeAiConnection) + {aiConnection: .claudeAiConnection} else . end) end)}' <<<"$current" |
  curl -fsS -X PATCH "$API/agents/$id" \
       -H "Authorization: Bearer $PAPERCLIP_API_KEY" -H 'Content-Type: application/json' -d @- |
  jq -r '"  ✔ \(.name // .agent.name): \(.adapterType // .agent.adapterType) \((.adapterConfig // .agent.adapterConfig).model)"'
}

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
  set_adapter "${AGENT_REVIEWER_ID:?}" "${AGENT_REVIEWER_MODEL:-$MODEL}"
  set_adapter "${AGENT_VISUAL_ID:?}" "${AGENT_VISUAL_MODEL:-$MODEL}"
  set_adapter "${AGENT_PROMPTS_ID:?}" "${AGENT_PROMPTS_MODEL:-$MODEL}"
  update_instructions "$AGENT_REVIEWER_ID" result-reviewer.md
  update_instructions "$AGENT_VISUAL_ID" visual-inspector.md
  update_instructions "$AGENT_PROMPTS_ID" prompt-generator.md
  exit 0
fi

create_agent() {
  local name=$1 title=$2 file=$3 capabilities=$4 model=$5
  jq -n --arg name "$name" --arg title "$title" --arg caps "$capabilities" --arg model "$model" \
        --arg type "$(adapter_for "$model")" \
        --rawfile instructions "paperclip/agents/$file" '{
      name: $name, role: "general", title: $title, capabilities: $caps,
      adapterType: $type,
      adapterConfig: { model: $model, cwd: "/test", timeoutSec: 3600, graceSec: 30 },
      runtimeConfig: { heartbeat: { enabled: false } },
      instructionsBundle: { files: { "AGENTS.md": $instructions } }
    }' |
  curl -fsS -X POST "$API/companies/$PAPERCLIP_COMPANY_ID/agents" \
       -H "Authorization: Bearer $PAPERCLIP_API_KEY" -H 'Content-Type: application/json' -d @- |
  jq -r '.id // .agent.id'
}

echo "AGENT_REVIEWER_ID=$(create_agent 'Result Reviewer' 'E2E Result Reviewer' result-reviewer.md 'Wertet Playwright-Ergebnisse aus' "${AGENT_REVIEWER_MODEL:-$MODEL}")"
echo "AGENT_VISUAL_ID=$(create_agent 'Visual Inspector' 'Responsive/Visual QA' visual-inspector.md 'Prüft Screenshots über alle Viewports' "${AGENT_VISUAL_MODEL:-$MODEL}")"
echo "AGENT_PROMPTS_ID=$(create_agent 'Prompt Generator' 'Fix-Prompt Writer' prompt-generator.md 'Erzeugt Claude-Code- und Claude-Design-Prompts' "${AGENT_PROMPTS_MODEL:-$MODEL}")"
echo "→ diese drei Zeilen in test/.env übernehmen"
