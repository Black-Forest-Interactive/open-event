#!/usr/bin/env python3
"""
Role check over every operation of the OpenAPI spec. ZAP and nuclei cannot find missing permission checks, because they do not
know who is allowed to do what. Expectation:
 - anonymous:    everything except /api/external and the public banner is rejected (401/403)
 - plain member: everything below /api/backoffice is rejected (401/403)
Writing operations use ids that do not exist and are only called if the path contains an id, so nothing is changed.
"""
import argparse
import json
import re

from scanlib import check_target, env, load_spec, request, session

METHODS = ("get", "post", "put", "delete")
PUBLIC = re.compile(r"^/api/external/|^/api/portal/image/event/\{eventId}/banner$")
# reference data a member may read in the portal as well, see AudienceGuardService / CategoryGuardService / SettingsGuardService
SHARED_READ = re.compile(r"^/api/backoffice/(audience|category)(/find/by/name|/search|/\{id})?$|^/api/backoffice/settings/title$")
NO_ID = "-1"


def sample(schema, schemas, depth=0):
    """Smallest body that can be deserialized, otherwise the request fails before the permission check is reached."""
    if "$ref" in schema:
        schema = schemas[schema["$ref"].rsplit("/", 1)[-1]]
    if "allOf" in schema:
        return sample(schema["allOf"][0], schemas, depth)
    if schema.get("enum"):
        return schema["enum"][0]
    kind, fmt = schema.get("type"), schema.get("format")
    if kind == "object" or "properties" in schema:
        if depth > 5:
            return {}
        return {k: sample(v, schemas, depth + 1) for k, v in schema.get("properties", {}).items()}
    if kind == "array":
        return []
    if kind in ("integer", "number"):
        return 1
    if kind == "boolean":
        return False
    return {"date": "2030-01-01", "date-time": "2030-01-01T10:00:00"}.get(fmt, "scan")


def build(path, operation, schemas):
    url = re.sub(r"\{[^}]+}", NO_ID, path)
    values = {p["name"]: sample(p.get("schema", {}), schemas) for p in operation.get("parameters", []) if p.get("in") == "query" and p.get("required")}
    query = [f"{k}={v}" for k, v in values.items() if not isinstance(v, (dict, list))]  # without objects, i.e. the optional pageable
    content = operation.get("requestBody", {}).get("content", {})
    body = json.dumps(sample(content["application/json"]["schema"], schemas)).encode() if "application/json" in content else None
    return url + ("?" + "&".join(query) if query else ""), body


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", required=True)
    args = parser.parse_args()

    base, spec, member = check_target(env("PORTAL_URL")), load_spec(), session("member")
    schemas = spec.get("components", {}).get("schemas", {})
    rows = []
    for path, item in sorted(spec["paths"].items()):
        for method in METHODS:
            if method not in item:
                continue
            is_search = path.endswith("/search") and method == "post"
            safe = method == "get" or is_search or "{" in path
            url, body = build(path, item[method], schemas)
            roles = []
            if not PUBLIC.search(path):
                roles.append(("anonym", None))
            if path.startswith("/api/backoffice/") and not (SHARED_READ.search(path) and (method == "get" or is_search)):
                roles.append(("mitglied", member))
            for role, login in roles:
                if not safe:
                    rows.append(("SKIP", role, method.upper(), path, "", "würde Daten ändern"))
                    continue
                status, _, _ = request(method.upper(), base + url, token=login.token() if login else None, body=body)
                verdict = "OK" if status in (401, 403) else "UNKLAR" if status in (400, 405, 415, 429) or status >= 500 else "FEHLER"
                rows.append((verdict, role, method.upper(), path, status, ""))

    count = {v: sum(r[0] == v for r in rows) for v in ("OK", "FEHLER", "UNKLAR", "SKIP")}
    summary = ", ".join(f"{v}: {n}" for v, n in count.items())
    with open(args.out, "w") as f:
        f.write(f"# Rollenprüfung\n\nZiel: {base}\n\n{summary}\n\n")
        f.write("FEHLER = die Anfrage kam an der Berechtigungsprüfung vorbei. UNKLAR = vor der Prüfung gescheitert, von Hand ansehen.\n\n")
        f.write("| Ergebnis | Rolle | Methode | Pfad | Status | Hinweis |\n|---|---|---|---|---|---|\n")
        for row in sorted(rows, key=lambda r: ["FEHLER", "UNKLAR", "SKIP", "OK"].index(r[0])):
            f.write("| " + " | ".join(map(str, row)) + " |\n")
    for row in rows:
        if row[0] in ("FEHLER", "UNKLAR"):
            print("  ", *row)
    print("  ", summary)
    return 1 if count["FEHLER"] else 0


if __name__ == "__main__":
    raise SystemExit(main())
