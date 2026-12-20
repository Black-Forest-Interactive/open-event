#!/usr/bin/env python3
"""
Cuts the OpenAPI spec down to the part a role may use, points it at the local auth proxy and fills in ids that really exist on the
test system. Without real ids most requests end with "not found" and the scanners never reach the interesting code.
"""
import argparse
import json

import yaml

from scanlib import env, load_spec, request

SEARCH = {"fullTextSearch": "", "from": None, "to": None, "ownEvents": True, "featured": False, "bookmarked": False,
          "participatingEvents": False, "onlyAvailableEvents": False}


def find_ids(proxy):
    """event and registration of the test user, because only those are accessible for all portal calls"""
    status, _, data = request("POST", f"{proxy}/api/portal/event/search?size=1", body=json.dumps(SEARCH).encode())
    content = json.loads(data).get("result", {}).get("content", []) if status == 200 else []
    if not content:
        return {}
    event = int(content[0]["id"])
    status, _, data = request("GET", f"{proxy}/api/portal/event/{event}/info")
    info = json.loads(data) if status == 200 else {}
    return {"event": event, "registration": ((info.get("registration") or {}).get("registration") or {}).get("id"),
            "share": ((info.get("share") or {}).get("share") or {}).get("id")}


def expand_pageable(operation):
    """The spec describes the paging as one object, but the backend reads page, size and sort"""
    params = operation.get("parameters", [])
    if any(p["name"] == "pageable" for p in params):
        paging = [("page", "integer", 0), ("size", "integer", 10), ("sort", "string", "id")]
        operation["parameters"] = [p for p in params if p["name"] != "pageable"] + [
            {"name": n, "in": "query", "required": True, "schema": {"type": t}, "example": v} for n, t, v in paging]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--role", choices=["member", "admin"], required=True)
    parser.add_argument("--proxy", required=True)
    parser.add_argument("--out", required=True)
    args = parser.parse_args()

    prefixes = ("/api/backoffice/",) if args.role == "admin" else ("/api/portal/", "/api/external/")
    spec, ids = load_spec(), find_ids(args.proxy) if args.role == "member" else {}
    ids["share"] = env("EXTERNAL_EVENT_ID", ids.get("share") or "00000000-0000-0000-0000-000000000000")
    spec["paths"] = {p: v for p, v in spec["paths"].items() if p.startswith(prefixes) or p + "/" in prefixes}
    spec["servers"] = [{"url": args.proxy}]
    for path, item in spec["paths"].items():
        kind = "share" if path.startswith("/api/external/event/") else "event" if path.startswith("/api/portal/event/") else \
            "registration" if path.startswith("/api/portal/registration/") else None
        for operation in item.values():
            expand_pageable(operation)
            for p in operation.get("parameters", []):
                if p.get("in") != "path":
                    continue
                value = ids.get("event") if p["name"] == "eventId" else ids.get(kind) if p["name"] == "id" else None
                p["example"] = value or (1 if p.get("schema", {}).get("type") == "integer" else "scan")
    with open(args.out, "w") as f:
        yaml.safe_dump(spec, f, sort_keys=False, allow_unicode=True)
    print(f"   {len(spec['paths'])} Pfade für {args.role}, Ids: {ids}")


if __name__ == "__main__":
    main()
