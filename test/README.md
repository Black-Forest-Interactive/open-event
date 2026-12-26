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
  run-local.sh           Playwright gegen einen kompletten lokalen Stack, siehe unten
  setup-agents.sh        legt die 3 Agenten einmalig per API an
  podman-compose.yml     paperclip (dauerhaft) + playwright (on demand via run-test.sh)
  paperclip/agents/*.md  Instruktionen der Agenten (hier anpassen, dann ./setup-agents.sh --update)
  paperclip/tools/       Werkzeuge der Agenten, im Container unter /test/tools (PNG-Kacheln/-Zuschnitt, Ticket pro Befund)
  playwright/            Playwright-Projekt (tests/routes.ts = Routenliste)
  artifacts/<RUN_ID>/    Screenshots, report.json, html-report, manifest.json   (gitignored)
  reports/<RUN_ID>/      Ergebnisse der Agenten                                  (gitignored)
```

## Einmal-Setup

1. `cp .env.example .env` und ausfüllen: Dev-URLs, Keycloak-Testuser, ein zweiter User für die Besucher-Sicht (`VISITOR_TEST_USER`), optional `EXTERNAL_EVENT_ID`.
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

## Lokales Modell (Ollama) statt Claude

Einzelne oder alle Agenten können auf OpenCode mit einem lokalen Ollama-Modell laufen (keine Tokens):

1. Modell mit ausreichend Kontext anlegen (Ollama-Standard 4096 Tokens ist zu klein):
   `ollama create gemma4-agent -f paperclip/ollama/Modelfile`
2. In `.env` das Modell setzen, z. B. nur für den Reviewer `AGENT_REVIEWER_MODEL=ollama/gemma4-agent`
   (`ollama/<name>` → OpenCode, sonst Claude Code). Anderer Modellname/Kontext: `OLLAMA_MODEL`, `OLLAMA_CONTEXT`.
3. `podman-compose -f podman-compose.yml up -d --force-recreate paperclip`, dann `./setup-agents.sh --update`.

Der Container erreicht Ollama über `slirp4netns:allow_host_loopback=true` als `10.0.2.2:11434`; Ollama bleibt auf `127.0.0.1`.
Beim Umstellen auf OpenCode löst `setup-agents.sh` die Claude-Abo-Bindung des Agenten und merkt sie sich in
`runtimeConfig.claudeAiConnection`; beim Zurückstellen auf ein Claude-Modell wird sie wiederhergestellt.

`run-test.sh` erzeugt vor den Agenten `artifacts/<RUN_ID>/summary.md` (`paperclip/tools/summarize-run.mjs`): fehlgeschlagene
Tests nach Ursache gruppiert, Flakes, Konsolenfehler, Requests, a11y. Kleine Modelle lesen sonst nur den Anfang der
mehrere MB großen JSON-Dateien. Einschätzung mit `gemma4:e4b` (8B): Reviewer und Prompt Generator brauchbar mit Nacharbeit,
Visual Inspector (viele Bilder, Kacheln, Tickets) besser bei Claude lassen.

## Lokaler Stack (ohne Dev-System)

`./run-local.sh` baut Backend und Frontends aus dem Arbeitsstand, startet alles in Containern und lässt Playwright dagegen laufen:
Postgres 18, OpenSearch, Keycloak, Mailpit, Backend, Portal (mit external-app) und Backoffice. `test/.env` wird dabei nicht gelesen.

```bash
./run-local.sh                                     # bauen, mit leeren Daten starten, alle Tests
VIEWPORTS=desktop-fhd ./run-local.sh test          # nur die Tests, gegen den laufenden Stack
./run-local.sh up                                  # nur bauen und starten, zum Ausprobieren
./run-local.sh down                                # stoppen und Daten löschen
```

| Dienst | Adresse | Zugang |
|---|---|---|
| Portal | http://localhost:8090 | `testuser` / `visitoruser`, Passwort wie Name |
| Backoffice | http://localhost:8091 | `adminuser` |
| Mailpit | http://localhost:8026 | – |
| Keycloak | http://localhost:8081 | `admin` |
| Postgres / OpenSearch / Backend | 5433 / 9201 / 8092 | `postgres` |

- `podman-compose.local.yml` beschreibt den Stack (in Portainer sichtbar als `open-event-local`), `local/realm.json` Rollen und Benutzer, `local/seed.py` Suchindizes, Einstellungen, Stammdaten und Mailvorlagen.
- Jeder Start (`up`) beginnt mit leeren Daten. Flyway läuft damit jedes Mal komplett durch.
- Die Mailvorlagen kommen aus `templates/` (nicht im Git); was dort fehlt, bekommt einen kurzen Ersatztext.
- Anders als auf Dev bricht ein Fehler beim Anlegen der Testdaten den Lauf ab (`STRICT_SEED=1`).
- **Hauskreise:** Das Login-Setup spielt den ganzen Ablauf durch (anlegen, finden, anfragen, aufnehmen, Neuigkeit, Link, Rolle, Zuständigkeit, Sicht des Mitglieds, Mails in Mailpit), siehe `playwright/tests/group-flows.ts`. Das passiert nur auf leeren Daten; weitere Läufe nehmen die vorhandenen Hauskreise (gesucht über den Titel) und legen keine neuen an.
- **Karte:** Der Karten-Key kommt aus der Umgebungsvariable `MAPS_API_KEY` beim Start (`MAPS_API_KEY=… ./run-local.sh up`). Ohne sie bleibt er leer. Er gehört nicht ins Git.
- Port 8081 muss frei sein: Die `local`-Konfiguration der Frontends erwartet Keycloak dort.

## Hinweise

- Die Agenten laufen mit `--dangerously-skip-permissions` (Paperclip-Default für `claude_local`). Deshalb sind Repo (`/workspace`) und Artefakte **read-only** gemountet; schreiben können sie nur nach `reports/`.
- **Testdaten Portal:** Das Login-Setup legt bei jedem Lauf über den Wizard neue Veranstaltungen als `TEST_USER` an („Sommerfest im Hof“, „Spieleabend im Gemeindehaus“), Termin jeweils der 15. des Folgemonats. Sie werden **bewusst nie gelöscht**: Die Datenmenge auf Dev wächst mit jedem Lauf (Last-Test). `VISITOR_TEST_USER` meldet sich beim neuen Sommerfest an und merkt es sich; `event-saved` (Merkliste) und `event-registrations` (Meine Anmeldungen) werden deshalb aus seiner Sicht aufgenommen, `event-own` (Meine Angebote) aus der von `TEST_USER`. Daraus entstehen die Detail-Screenshots `event-details-organizer` (mit Gästeliste), `event-details-participant` (angemeldeter Besucher), `event-details-visitor` und `event-details-visitor-participate` (Besucher mit offenem Anmelde-Sheet).
  Ohne `VISITOR_TEST_USER` wird nur das Sommerfest angelegt, die Besucher-Sicht kommt dann aus vorhandenen fremden Events (falls es welche gibt). `SEED_EVENTS=0` macht den Lauf rein lesend; Ids dann per `OWN_EVENT_ID`/`VISITOR_EVENT_ID`/`PARTICIPANT_EVENT_ID` oder automatisch von den Boards.
- Der Wizard „Veranstaltung erstellen“ wird zusätzlich in jedem Schritt befüllt fotografiert (`event-create-1-event` … `event-create-4-summary`), ohne zu speichern.
- **Dialoge, Sheets, Menüs** und die Entdecken-Ansichten (Karten, Kalender, Landkarte) werden über `playwright/tests/portal-overlays.ts` geöffnet und fotografiert, aber nie abgeschickt. Ansichten, die es nur auf kleinen bzw. großen Bildschirmen gibt (`nav-drawer`, `event-board-filter-sheet`, `event-board-cards/calendar/map`), werden in den übrigen Viewports übersprungen; `event-manage-participant-add` braucht die Rolle zum Verwalten von Anmeldungen.
- Adressen und Finder werden aus Sicht des Besuchers aufgenommen: Das Setup legt einmalig eine Adresse und bei jedem Lauf einen neuen Finder mit zwei Bewertungen an. Ältere App-Stände schicken dabei leere Koordinaten, die das Backend ablehnt (400); das Setup ergänzt sie (`ensureAddress`). Das kann raus, sobald die Korrektur auf der Zielumgebung läuft.
- `activity-mocked` und `activity-menu-mocked` zeigen **erfundene** Benachrichtigungen (API-Antwort simuliert), damit alle Arten von Einträgen zu sehen sind. `activity` ist die echte Seite; sie füllt sich durch die Anmeldungen des Besuchers.
- Das Plakat in `event-share-poster` bleibt im Screenshot leer: Headless-Chromium zeigt keine PDFs an.
- Routen mit `:id` werden übersprungen, solange keine Id vorliegt (env oder Setup), z. B. `EXTERNAL_EVENT_ID`.
- Neue Routen in `playwright/tests/routes.ts` ergänzen.
- Die App scrollt in `mat-sidenav-content`, nicht im Dokument – `fullPage` zeigt daher nur den ersten Bildschirm. Zusätzlich entstehen `<route>.scrollN.png` (inneren Container um je eine Bildschirmhöhe weitergescrollt, max. 6).
- Layout-Heuristiken messen auch gerenderte Textzeilen: Text auf Text (`text-overlap`), Text außerhalb seiner Box (`text-overflow`) und von fremden Elementen verdeckte Inhalte (`occluded`).
- Onboarding-Touren (driver.js) werden im Test als „schon gesehen“ markiert, damit sie die Screenshots nicht verdecken. `SHOW_TOURS=1` lässt sie an.
- Dark-Mode-Screenshots schalten über die App-Einstellung (`localStorage.darkMode` + Reload) um, nicht über ein nachträglich gesetztes `html.dark`.
- Vom Browser oder der App abgebrochene Requests (`net::ERR_ABORTED`, „Load request cancelled“) gelten nicht als Fehler.
- Der Login läuft einmal pro App über die Keycloak-Seite (`tests/auth.setup.ts`), die Session wird für alle Viewports wiederverwendet. Für die admin-app ggf. `ADMIN_TEST_USER`/`ADMIN_TEST_PASSWORD` mit Admin-Rollen setzen.
- **Paperclip-Bug #18557** (Claude-Verbindungstest: „claude-agent-acp resolves outside the selected provider root“): umgangen über `PAPERCLIP_ACPX_PROVIDER_PACKAGE_ROOT/_MANIFEST` in `podman-compose.yml`. Kann raus, sobald der Fix (#20710) im Image ist.
- **Paperclip-Bug #13806** (Agent kann sein eigenes Issue evtl. nicht schließen): `run-test.sh` wertet einen Schritt auch dann als fertig, wenn die erwarteten Report-Dateien vorliegen.
