#!/usr/bin/env python3
"""Base data for the empty local stack: search indices, settings, master data and mail templates."""
import json
import pathlib
import subprocess
import time
import urllib.parse
import urllib.request

API = "http://localhost:8091/api/backoffice"
KEYCLOAK = "http://localhost:8081/realms/open-church/protocol/openid-connect/token"
TEMPLATES = pathlib.Path(__file__).resolve().parents[2] / "templates"

SETTINGS = {
    "text.title": ("Open House 2026", "STRING"),
    "default.language": ("de", "STRING"),
    "url.portal": ("http://localhost:8090", "URL"),
    "url.share": ("http://localhost:8090/external", "URL"),
}
CATEGORIES = ["Gemeinschaft", "Glaube", "Kulinarik", "Musik", "Spiele", "Sport"]
AUDIENCES = ["Erwachsene", "Familien", "Jugendliche", "Senioren"]
AREAS = [("Weststadt", 48.775, 9.155, 900), ("Nordstadt", 48.80, 9.18, 1000), ("Südstadt", 48.755, 9.17, 800)]
PROPERTIES = [
    {"name": "Gemeinschaft", "type": "NUMBER", "minValue": 1, "maxValue": 5, "description": "1 = wir treffen uns zum Thema, 5 = wir teilen den Alltag"},
    {"name": "Bibel & Theologie", "type": "NUMBER", "minValue": 1, "maxValue": 5, "description": "1 = kurzer Impuls, 5 = intensives Bibelstudium"},
    {"name": "Kinder willkommen", "type": "BOOLEAN"},
]
RESPONSIBILITIES = ["Essen", "Kinderbetreuung", "Lobpreis"]
SUBJECTS = {
    "group.announcement.added": "Neuigkeit aus ${content.group.title}",
    "group.member.requested": "Neue Anfrage für ${content.group.title}",
    "group.member.confirmed": "Willkommen bei ${content.group.title}",
    "group.member.rejected": "Deine Anfrage bei ${content.group.title}",
    "room.booking.requested": "Neue Raumanfrage: ${content.room.name}",
    "room.booking.confirmed": "Raumbuchung freigegeben: ${content.room.name}",
    "room.booking.rejected": "Raumbuchung abgelehnt: ${content.room.name}",
    "room.booking.expired": "Raumanfrage abgelaufen: ${content.room.name}",
    "room.booking.canceled": "Raumbuchung storniert: ${content.room.name}",
}


def login():
    form = {"client_id": "open-church-backoffice", "grant_type": "password", "username": "adminuser", "password": "adminuser", "scope": "openid"}
    with urllib.request.urlopen(KEYCLOAK, urllib.parse.urlencode(form).encode()) as response:
        return json.load(response)["access_token"]


TOKEN = login()


def call(method, path, body=None):
    data = None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(f"{API}/{path}", data, {"Authorization": f"Bearer {TOKEN}", "Content-Type": "application/json"}, method=method)
    try:
        with urllib.request.urlopen(request) as response:
            text = response.read()
            return json.loads(text) if text else None
    except urllib.error.HTTPError as error:
        raise SystemExit(f"{method} {path}: HTTP {error.code} {error.read().decode()[:500]}")


def setup_indices():
    keys = [info["key"] for info in call("GET", "search")]
    for key in keys:
        call("POST", f"search/{key}")
    for _ in range(60):
        if all(info["status"] == "READY" for info in call("GET", "search")):
            return keys
        time.sleep(1)
    raise SystemExit("search indices are not ready")


def update_settings():
    existing = {entry["key"]: entry["id"] for entry in call("GET", "settings?size=100")["content"]}
    for key, (value, kind) in SETTINGS.items():
        body = {"key": key, "value": value, "type": kind}
        call("PUT", f"settings/{existing[key]}", body) if key in existing else call("POST", "settings", body)


def sql(statement):
    command = ["podman", "exec", "-i", "open-event-local_postgres_1", "psql", "-U", "postgres", "-v", "ON_ERROR_STOP=1", "-qAt"]
    return subprocess.run(command, input=statement, text=True, check=True, capture_output=True).stdout


def quote(value):
    return "'" + value.replace("'", "''") + "'"


def create_templates():
    types = [line.split("|") for line in sql("SELECT id, key FROM open_event.notification_type").split()]
    statements = []
    for type_id, key in types:
        file = TEMPLATES / f"{key}.html"
        content = file.read_text() if file.exists() else f"Benachrichtigung {key} von ${{actor.name}}"
        values = [type_id, quote(SUBJECTS.get(key, key)), "'de'", quote(content), str(not file.exists()).lower(), "now()"]
        statements.append(f"INSERT INTO open_event.notification_template(type_id, subject, lang, content, plain, created) VALUES ({', '.join(values)});")
    sql("SET standard_conforming_strings = on;\n" + "\n".join(statements))
    return types


call("GET", "account/validate?lang=de")
indices = setup_indices()
update_settings()
for name in CATEGORIES:
    call("POST", "category", {"name": name, "iconUrl": ""})
for name in AUDIENCES:
    call("POST", "audience", {"name": name, "iconUrl": ""})
for name, lat, lon, radius in AREAS:
    call("POST", "group/area", {"name": name, "lat": lat, "lon": lon, "radius": radius})
for entry in PROPERTIES:
    call("POST", "group/property", entry)
for name in RESPONSIBILITIES:
    call("POST", "group/responsibility", {"name": name})
print(f"  ✔ Grunddaten: {len(indices)} Suchindizes, {len(create_templates())} Mailvorlagen, Stammdaten")
