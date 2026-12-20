#!/usr/bin/env python3
"""Collects the findings of all scanners of a run in summary.md"""
import glob
import json
import os
import sys

ORDER = ["critical", "high", "medium", "low", "info", "informational", "unknown"]
out, rows = sys.argv[1], []
for file in glob.glob(f"{out}/zap-*.json"):
    with open(file) as f:
        for site in json.load(f).get("site", []):
            for a in site["alerts"]:
                rows.append((a["riskdesc"].split(" ")[0].lower(), os.path.basename(file)[:-5], a["alert"], a["count"], a["instances"][0]["uri"] if a["instances"] else ""))
for file in glob.glob(f"{out}/nuclei-*.jsonl"):
    found = {}
    with open(file) as f:
        for line in filter(str.strip, f):
            r = json.loads(line)
            for e in r if isinstance(r, list) else [r]:
                entry = found.setdefault(e["template-id"], [e["info"]["severity"], e["info"]["name"], 0, e.get("matched-at", "")])
                entry[2] += 1
    rows += [(sev, os.path.basename(file)[:-6], name, n, url) for sev, name, n, url in found.values()]

rows.sort(key=lambda r: ORDER.index(r[0]) if r[0] in ORDER else 99)
with open(f"{out}/summary.md", "w") as f:
    f.write("# Security-Scan\n\n| Risiko | Quelle | Befund | Anzahl | Beispiel |\n|---|---|---|---|---|\n")
    for r in rows:
        f.write("| " + " | ".join(str(c).replace("|", "\\|")[:160] for c in r) + " |\n")
print("■", ", ".join(f"{k}: {sum(r[0] == k for r in rows)}" for k in ORDER if any(r[0] == k for r in rows)) or "keine Befunde")
