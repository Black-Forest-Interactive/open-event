# Security-Scan (ZAP + nuclei + Rollenprüfung)

Prüft ein **Testsystem** von außen. Voraussetzungen auf dem Rechner: `podman`, `python3` mit PyYAML, `envsubst`. Die Scanner laufen als Container.

| Modus | Was passiert | Last auf dem Ziel |
|---|---|---|
| `baseline` | ZAP passiv (Header, Cookies, Informationslecks) und nuclei (bekannte Fehlkonfigurationen, eigene Prüfungen aus `nuclei/`), ohne Login | gering |
| `authz` | Ruft die Operationen der OpenAPI-Datei anonym und als normales Mitglied auf und erwartet 401/403, wo die Rolle nichts zu suchen hat | gering |
| `api` | Aktiver Scan der REST-API mit Login (ZAP active, nuclei DAST): SQL-Injection, Path Traversal, XSS, Command-/Template-Injection, XXE … | hoch |
| `all` | alles nacheinander | hoch |

```bash
./run-security-scan.sh baseline
./run-security-scan.sh authz
./run-security-scan.sh api
./run-security-scan.sh api --allow-writes    # siehe unten
```

Ergebnisse liegen in `test/reports/security-<datum>-<zeit>/` (gitignored): `summary.md` (alle Scanner), `authz.md`, `zap-*.html`, `nuclei-*.txt`. Exit-Code 1 bedeutet: Rollenprüfung mit Befund oder ein Schritt ist gescheitert. Befunde von ZAP und nuclei ändern den Exit-Code nicht.

## Einrichtung

Zusätzlich zu den vorhandenen Werten in `test/.env`:

```bash
# exakte Hostnamen, die gescannt werden dürfen. Alles andere wird abgelehnt - hier nie ein Produktivsystem eintragen
SECURITY_ALLOWED_HOSTS=<dev-portal-host>,<dev-admin-host>
KEYCLOAK_URL=https://<keycloak-host>          # bei älteren Installationen inkl. /auth
KEYCLOAK_REALM=<realm>
KEYCLOAK_PORTAL_CLIENT=<client der portal-app>
KEYCLOAK_ADMIN_CLIENT=<client der admin-app>
ADMIN_TEST_USER=                              # ohne ihn wird die Backoffice-API im Modus api nicht gescannt
ADMIN_TEST_PASSWORD=
# optional
# SECURITY_RATE=15              Anfragen pro Sekunde
# SECURITY_SCAN_MINUTES=60      Obergrenze für den aktiven ZAP-Scan, je Rolle
# SECURITY_PROXY_PORT=8899      lokaler Port des Auth-Proxys (ZAP selbst nutzt 8898)
# OPENAPI_FILE=                 sonst die jüngste aus backend/build
# ZAP_IMAGE= / NUCLEI_IMAGE=    z. B. um Versionen festzuhalten
```

`TEST_USER` muss ein **normales Mitglied ohne `*.admin`-Rollen** sein, sonst meldet die Rollenprüfung jede Backoffice-Route. Die OpenAPI-Datei entsteht beim Bauen des Backends (`./gradlew clean classes`; ohne `clean` enthält sie nur die zuletzt geänderten Controller, das Skript bricht dann ab) und sollte zum Stand auf dem Testsystem passen. Legt man vorher eine geteilte Veranstaltung als `TEST_USER` an, erreicht der Scan deutlich mehr Code, weil echte Ids eingesetzt werden.

## Schutz des Testsystems

- Die Scanner sprechen im Modus `api` nur mit `auth_proxy.py` auf `127.0.0.1`. Er hängt das Token an, erneuert es, begrenzt die Rate und lässt ohne `--allow-writes` nur Lesezugriffe und Suchen durch.
- `--allow-writes` scannt auch schreibende Portal- und External-Routen. Das legt sehr viele Datensätze an und löst Mails, Telegram-Nachrichten und Geocoding-Anfragen an OpenStreetMap aus. Vorher `mail.enabled` und `telegram.enabled` auf dem Testsystem abschalten und ein Datenbank-Backup anlegen. Als Bestätigung ist `SECURITY_SIDE_EFFECTS_OFF=1` nötig.
- Schreibende Backoffice-Routen werden nie aktiv gescannt. `authz` ruft sie mit der nicht vorhandenen Id `-1` auf; Routen ohne Id im Pfad, die Daten anlegen würden, werden übersprungen (`SKIP`).
- nuclei läuft ohne interactsh. Es gehen keine Rückmeldungen an öffentliche Server, dafür werden blinde SSRF-Lücken nicht gefunden.

## Ergebnisse einordnen

Treffer von ZAP und nuclei sind Verdachtsfälle. „SQL Injection" mit dem Hinweis *page results were successfully manipulated* entsteht zum Beispiel auch, wenn eine Fehlerseite nur den aufgerufenen Pfad wiederholt. Vor einer Änderung die Anfrage von Hand wiederholen und ins Backend-Log sehen.

## Grenzen

ZAP und nuclei finden Injection und Fehlkonfiguration, aber keine fachlichen Berechtigungsfehler. `authz` deckt die Trennung Mitglied/Backoffice ab, **nicht** den Zugriff auf fremde Objekte innerhalb des Portals. Dafür braucht es Tests im Backend.
