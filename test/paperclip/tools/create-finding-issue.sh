#!/usr/bin/env bash
# Creates one Paperclip issue for one visual finding, as sub-issue of the current task, with screenshots attached
# and embedded in the description.
#
#   create-finding-issue.sh <title> <body.md> <major|minor|cosmetic> <image.png>...
#
# Uses the env Paperclip injects into agent runs: PAPERCLIP_API_URL, PAPERCLIP_API_KEY, PAPERCLIP_COMPANY_ID,
# PAPERCLIP_TASK_ID (parent), PAPERCLIP_RUN_ID. PARENT_ISSUE_ID overrides the parent.
# Prints the new issue's identifier and id.
set -euo pipefail

title=${1:?title}
body_file=${2:?body.md}
severity=${3:?severity}
shift 3
(( $# )) || { echo "at least one screenshot is required" >&2; exit 1; }
for img in "$@"; do [[ -s $img ]] || { echo "missing image: $img" >&2; exit 1; }; done

: "${PAPERCLIP_API_URL:?}" "${PAPERCLIP_API_KEY:?}" "${PAPERCLIP_COMPANY_ID:?}"
parent=${PARENT_ISSUE_ID:-${PAPERCLIP_TASK_ID:?PAPERCLIP_TASK_ID or PARENT_ISSUE_ID}}
API="${PAPERCLIP_API_URL%/}/api"
auth=(-H "Authorization: Bearer $PAPERCLIP_API_KEY")
[[ -n ${PAPERCLIP_RUN_ID:-} ]] && auth+=(-H "X-Paperclip-Run-Id: $PAPERCLIP_RUN_ID")

case $severity in
  major) priority=high ;;
  minor) priority=medium ;;
  *) priority=low ;;
esac

body=$(cat "$body_file")
issue=$(jq -n --arg t "$title" --arg d "$body" --arg p "$parent" --arg prio "$priority" \
          '{title:$t, description:$d, status:"todo", priority:$prio, parentId:$p}' |
        curl -fsS "${auth[@]}" -H 'Content-Type: application/json' -X POST "$API/companies/$PAPERCLIP_COMPANY_ID/issues" -d @-)
id=$(jq -r '.id' <<<"$issue")
identifier=$(jq -r '.identifier // .id' <<<"$issue")

images=""
for img in "$@"; do
  path=$(curl -fsS "${auth[@]}" -X POST "$API/companies/$PAPERCLIP_COMPANY_ID/issues/$id/attachments" \
           -F "file=@$img;type=image/png" | jq -r '.contentPath')
  images+=$'\n'"![$(basename "$img")]($path)"
done

jq -n --arg d "$body"$'\n\n## Screenshots'"$images" '{description:$d}' |
  curl -fsS "${auth[@]}" -H 'Content-Type: application/json' -X PATCH "$API/issues/$id" -d @- >/dev/null

echo "$identifier $id"
