# E2E-Test-Pipeline (Playwright + Paperclip)

Automatisierte E2E-QS für portal-app, admin-app und external-app gegen die Dev-Umgebung:

1. **Playwright** (Container) besucht jede Route in 6 Viewports (mobile-android, mobile-ios, tablet-portrait, tablet-landscape, desktop-hd, desktop-fhd), macht Full-Page-Screenshots (Light + Dark), sammelt JS-Fehler, fehlgeschlagene Requests, a11y-Verstöße (axe) und Layout-Heuristiken (Overflow, abgeschnittene Texte, Überlappungen, Touch-Ziele, mat-icon-Größen).
2. **Paperclip** (Container) verteilt den Lauf an drei Claude-Code-Agenten:
   - **A – Result Reviewer** → `reports/<RUN_ID>/review.md`
   - **B – Visual Inspector** → `reports/<RUN_ID>/visual-findings.md` + **ein Paperclip-Ticket pro Befund** (Sub-Issue, mit markiertem Ausschnitt des Fehlers; Bilder auch unter `reports/<RUN_ID>/findings/`)
   - **C – Prompt Generator** → `reports/<RUN_ID>/prompts.md` (für Claude Code) + `design-prompts.md` (für Claude Design)

```
test/
  run-test.sh            Gesamtlauf
  setup-agents.sh        legt die 3 Agenten einmalig per API an
  podman-compose.yml     paperclip (dauerhaft) + playwright (on demand via run-test.sh)
  paperclip/agents/*.md  Instruktionen der Agenten (hier anpassen, dann ./setup-agents.sh --update)
  paperclip/tools/       Werkzeuge der Agenten, im Container unter /test/tools (PNG-Kacheln/-Zuschnitt, Ticket pro Befund)
  playwright/            Playwright-Projekt (tests/routes.ts = Routenliste)
  artifacts/<RUN_ID>/    Screenshots, report.json, html-report, manifest.json   (gitignored)
  reports/<RUN_ID>/      Ergebnisse der Agenten                                  (gitignored)
```

## Einmal-Setup

1. `cp .env.example .env` und ausfüllen: Dev-URLs, Keycloak-Testuser, optional `EVENT_ID`/`EXTERNAL_EVENT_ID`.
   Secrets erzeugen: `openssl rand -hex 32` für `BETTER_AUTH_SECRET`, `PAPERCLIP_AGENT_JWT_SECRET`, `PAPERCLIP_TOOL_ACTION_SIGNING_SECRET`.
2. Paperclip starten: `podman-compose -f podman-compose.yml up -d paperclip` → http://localhost:3100
3. Im UI: Konto anlegen → **Claim this instance** → Company anlegen (z. B. „open-event Test“).
4. Claude-Abo verbinden: **Apps → Connections → Claude** (Browser-Login, landet im Volume `paperclip-data`).
   Alternative: `claude setup-token` auf dem Host ausführen und als `CLAUDE_CODE_OAUTH_TOKEN` in `.env` eintragen.
5. Board-API-Key (`pcp_board_…`) im UI erzeugen, Key + Company-ID in `.env` (`PAPERCLIP_API_KEY`, `PAPERCLIP_COMPANY_ID`).
6. `./setup-agents.sh` → gibt `AGENT_*_ID=` aus, in `.env` übernehmen.
   (Falls der API-Aufruf scheitert: die drei Agenten im UI anlegen, Adapter *Claude Code (claude_local)*, Arbeitsverzeichnis `/test`, Instruktionen aus `paperclip/agents/*.md`, und die IDs eintragen.)

## Benutzung

Die Tests sind in zwei Suites getrennt, jede mit eigenem Lauf, eigenen Paperclip-Tickets und eigenen Reports:

| Suite | Apps | RUN_ID |
|---|---|---|
| `portal` | portal-app + external-app | `portal-<datum>-<zeit>` |
| `backoffice` | admin-app | `backoffice-<datum>-<zeit>` |

```bash
./run-test.sh portal                               # Playwright + alle Agenten
./run-test.sh backoffice
./run-test.sh all                                  # beide nacheinander (zwei getrennte Läufe)
./run-test.sh portal --no-agents                   # nur Tests + Screenshots
./run-test.sh backoffice --agents-only <RUN_ID>    # Agenten erneut auf einen bestehenden Lauf
VIEWPORTS=mobile-android,desktop-fhd ./run-test.sh portal --no-agents   # eingeschränkt
```

Ergebnisse:
- `artifacts/<RUN_ID>/screenshots/index.html` – Galerie, alle Viewports einer Route nebeneinander
- `artifacts/<RUN_ID>/screenshots/<app>/<viewport>/<route>.png` (+ `.dark.png`) – direkt in **Claude Design** hochladbar
- `artifacts/<RUN_ID>/html-report/index.html` – Playwright-Report mit Traces
- `reports/<RUN_ID>/prompts.md` – Prompts zum Einfügen in Claude Code
- `reports/<RUN_ID>/design-prompts.md` – Prompts + zugehörige Screenshots für Claude Design

Fortschritt der Agenten live im Paperclip-UI (Issue „E2E Portal … / E2E Backoffice … – <RUN_ID>“ mit Sub-Issues).

## Hinweise

- Die Agenten laufen mit `--dangerously-skip-permissions` (Paperclip-Default für `claude_local`). Deshalb sind Repo (`/workspace`) und Artefakte **read-only** gemountet; schreiben können sie nur nach `reports/`.
- Routen mit `:id` werden übersprungen, solange `EVENT_ID` / `EXTERNAL_EVENT_ID` fehlen.
- Neue Routen in `playwright/tests/routes.ts` ergänzen.
- Die App scrollt in `mat-sidenav-content`, nicht im Dokument – `fullPage` zeigt daher nur den ersten Bildschirm. Zusätzlich entstehen `<route>.scrollN.png` (inneren Container um je eine Bildschirmhöhe weitergescrollt, max. 6).
- Layout-Heuristiken messen auch gerenderte Textzeilen: Text auf Text (`text-overlap`), Text außerhalb seiner Box (`text-overflow`) und von fremden Elementen verdeckte Inhalte (`occluded`).
- Onboarding-Touren (driver.js) werden im Test als „schon gesehen“ markiert, damit sie die Screenshots nicht verdecken. `SHOW_TOURS=1` lässt sie an.
- Dark-Mode-Screenshots schalten über die App-Einstellung (`localStorage.darkMode` + Reload) um, nicht über ein nachträglich gesetztes `html.dark`.
- Vom Browser oder der App abgebrochene Requests (`net::ERR_ABORTED`, „Load request cancelled“) gelten nicht als Fehler.
- Der Login läuft einmal pro App über die Keycloak-Seite (`tests/auth.setup.ts`), die Session wird für alle Viewports wiederverwendet. Für die admin-app ggf. `ADMIN_TEST_USER`/`ADMIN_TEST_PASSWORD` mit Admin-Rollen setzen.
- **Paperclip-Bug #18557** (Claude-Verbindungstest: „claude-agent-acp resolves outside the selected provider root“): umgangen über `PAPERCLIP_ACPX_PROVIDER_PACKAGE_ROOT/_MANIFEST` in `podman-compose.yml`. Kann raus, sobald der Fix (#20710) im Image ist.
- **Paperclip-Bug #13806** (Agent kann sein eigenes Issue evtl. nicht schließen): `run-test.sh` wertet einen Schritt auch dann als fertig, wenn die erwarteten Report-Dateien vorliegen.
