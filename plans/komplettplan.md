# Komplettplan Open Event

Stand: 30.12.2026. Grundlage ist das Claude Design „Open Event im Black Forest Design“ mit den Bereichen Desktop, Zustände und Tour, Handy und Dunkel.
Dieser Plan zeigt, was das Design verlangt, was davon fertig ist und was fehlt. Die Einzelheiten zu erledigten Schritten stehen in `PLAN.md`.

**Zeichen:** ✅ fertig · 🟡 teilweise fertig · ⬜ offen · ➖ bewusst nicht vorgesehen

## Übersicht

| Phase | Thema | Stand | Was noch fehlt |
|---|---|---|---|
| 1 | Portal im neuen Design | ✅ | kleine Abweichungen, siehe Phase 12 |
| 2 | Hauskreise | ✅ | kleine Abweichungen, siehe Phase 12 |
| 3 | Core in Schichten, Module, Menü | ✅ | – |
| 4 | Sites, Berechtigungen, Räume, Raumbuchung | ✅ | Gruppen je Site (Phase 8) |
| 5 | Venues, Bestuhlung, Event am Venue | ✅ | – |
| 6 | Tickets und Einlass | ✅ | – |
| 7 | Sitzplätze | ✅ | – |
| 8 | Gruppen, Termine und Rückmeldungen | ✅ | Push aufs Handy ist noch offen |
| 9 | Kinder & Jugend, Mitarbeiterplan | 🟡 | Abwesenheiten, Musikteam |
| 10 | Lobpreis, Lieder und Ablauf | ⬜ | alles |
| 11 | Schwarzes Brett | ⬜ | alles |
| 12 | Restliche Abweichungen vom Design | ⬜ | Liste unten |

**Reihenfolge:** 6 → 7 → 8 → 9 → 10. Phase 9 und 10 brauchen die Termine mit Rückmeldung aus Phase 8. Phase 11 hängt an nichts und lässt sich vorziehen. Phase 12 geht in kleinen Stücken zwischendurch.

## So gehen wir vor

Jede Phase läuft in denselben kleinen Schritten, nach jedem Schritt gibst du den nächsten frei:

1. **Datenmodell** besprechen, vorher nachsehen, was es schon gibt.
2. **Backend**: Tabellen, Logik, Tests.
3. **Endpunkte** mit Rechteprüfung.
4. **Portal**, abgeglichen mit dem Design. Abweichungen werden genannt.
5. **Admin-App**, soweit nötig.
6. **Benachrichtigungen** in der App und per Mail.
7. **Prüfung** mit ganzer Backend-Suite und im Browser (Desktop, Handy), danach dieser Plan und `PLAN.md`.

Feste Regeln:

- Kein `ALTER TABLE` und keine neue Flyway-Version ohne Absprache. Migrationen enthalten keine Daten.
- Allgemeine Bausteine liegen in `core/base` und kennen ihre Nutzer nicht. Event, Gruppe und Site kennen sich nicht gegenseitig, außer dass die Gruppe Event und Site nutzen darf. `LayerTest` prüft das.
- Fachliche Rechte hängen an der Person und kommen aus Berechtigungs-Sets, nicht aus Keycloak.
- Jeder fachliche Bereich ist ein Modul, das sich abschalten lässt.

---

## Phase 1: Portal im neuen Design ✅

- ✅ Farben hell und dunkel, Kopfzeile, Seitenleiste, untere Leiste auf dem Handy, Menü, Einführungs-Tour
- ✅ Entdecken als Liste, Kacheln, Kalender und Karte, mit Filtern
- ✅ Event-Seite für Besucher, Angemeldete und Veranstalter
- ✅ Teilnehmen, ändern, absagen, Warteliste
- ✅ Meine Anmeldungen, Merkliste, Meine Angebote
- ✅ Event anlegen in vier Schritten, bearbeiten, kopieren, absagen, löschen
- ✅ Teilnehmer verwalten, Nachricht senden, Export
- ✅ Teilen per Link, QR-Code und Plakat, Freigabeseite in der External-App
- ✅ Finder, Adressen, Benutzerprofil, Benachrichtigungen, Feedback, Datenschutz, Fehlerseiten

## Phase 2: Hauskreise ✅

- ✅ Übersicht mit Liste, Karte, Filtern und Suche
- ✅ Detailseite, Anfrage zum Kennenlernen, freie Plätze
- ✅ Gründen, bearbeiten, verwalten, Rollen und Zuständigkeiten
- ✅ Mitgliederliste mit eigener Freigabe von Telefon, E-Mail und Geburtstag
- ✅ Neuigkeiten, Links, Gruppenchats, Treffpunkte, Events der Mitglieder
- ✅ E-Mail an alle über das eigene Mailprogramm
- ➖ Export der Mitgliederliste
- ➖ Festlegen, bei wem ein einzelnes Treffen stattfindet

## Phase 3: Core in Schichten, Module, Menü ✅

- ✅ Aufteilung in `platform`, `base` und `module`
- ✅ Module lassen sich im Backoffice schalten
- ✅ Das Backend liefert das Menü, die Admin-App ordnet es an

## Phase 4: Sites, Berechtigungen, Räume ✅

Das Design hat dafür keine eigenen Seiten. Der Stil folgt den Hauskreisen.

- ✅ Site mit Adresse, Status und Bild
- ✅ Berechtigungs-Sets je Site, direkt oder über eine Gruppe
- ✅ Räume, buchende Gruppen, Einzel- und Serienbuchung
- ✅ Freigaben im Portal und per Link aus der Mail, Ablauf nach 3 Tagen
- ✅ Meine Buchungen, Benachrichtigungen
- 🟡 Rollen an der Site: `room.book`, `room.manage` und `ticket.scan` wirken. `group.read` und `group.manage` wirken für Gruppen mit Site. `venue.manage` gibt es, hat aber noch keine Wirkung.

## Phase 5: Venues und Bestuhlung ✅

- ✅ Ein Venue je Raum, für alle oder nur für bestimmte Gruppen
- ✅ Bestuhlungen mit Sitzblöcken, Stehbereichen, Reihen und Platzarten, Editor mit Raumplan
- ✅ Venue im Event wählen, der Raum wird mitgebucht oder eine vorhandene Buchung übernommen
- ✅ Venue in der Admin-App und auf der Freigabeseite
- ✅ Kleine Extras im Editor: Bühne einzeichnen, Schnelleingabe der Reihen → Phase 7

---

## Phase 6: Tickets und Einlass ✅

Design: Details mit Tickets, Tickets buchen (3 Schritte), Meine Tickets, Tickets absagen, Einlass, Tickets & Einlass.

**Fertig**

- ✅ Ein Ticket je Person mit eigenem Code und QR-Code, abgeglichen mit der Anmeldung
- ✅ Einstellungen am Event: Warteliste, Absagefrist, Einlasszeit
- ✅ Meine Tickets: blättern, Namen vergeben, einzelne Tickets zurückgeben
- ✅ Zahl der Tickets in „Meine Anmeldungen“
- ✅ Endpunkte für den Einlass, mehrfaches Scannen zählt nur einmal
- ✅ 6.1 Scanner-Seite mit Kamera, Suche und Zurücknehmen, dazu die Rolle `ticket.scan` für Helfer an der Site
- ✅ 6.2 Seite „Tickets & Einlass“ für den Veranstalter: Kennzahlen, Ticketliste mit Filter, Stornieren einer Auswahl, CSV-Export, Einstellungen
- ✅ 6.3 Verlauf der Check-ins je 5 Minuten auf derselben Seite, bei langem Einlass in größeren Schritten
- ✅ 6.4 Höchstzahl Tickets je Anmeldung, bei neuen Events mit 4 vorbelegt
- ✅ 6.5 Buchen in drei Schritten: Anzahl, Namen und Datenschutz, Bestätigung. Der Zeitpunkt der Datenschutz-Bestätigung wird gespeichert. Die Platzwahl kommt mit Phase 7
- ✅ 6.6 Tickets per Mail und als PDF, dazu ein Storno-Link ohne Anmeldung über die External-App
- ✅ 6.7 Tickets für Gäste ohne Konto auf eigener Seite in der External-App, mit Namen und Datenschutz-Haken. Bis zur Bestätigung per Mail sind die Plätze 30 Minuten gehalten
- ✅ 6.8 Ticketzahlen, Ticketliste und Stornieren am Event in der Admin-App. Den Scanner gibt es nur im Portal
- ✅ 6.9 „Einlass ab …“ unter dem Datum auf der Event-Seite im Portal und auf der Freigabeseite
- ✅ 6.10 Der Eingang wird beim Scannen gespeichert und bei „Schon eingecheckt“, in der Ticketliste und im CSV-Export gezeigt
- ✅ 6.11 Helfer scannen auch bei Events ohne Venue. Dafür reicht die Rolle `ticket.scan` an irgendeiner aktiven Site

## Phase 7: Sitzplätze ✅

Design: Sitzplan, Tickets buchen, Plätze vorreservieren, Schritt „Sonstiges“ beim Anlegen.

**Schon da:** die Tabelle `seat_reservation`, noch unbenutzt. Dazu Bestuhlungen mit Platzarten.

**Schon entschieden:** Vorreservierungen haben einen freien Namen. Plätze werden 5 Minuten gehalten. Wer bei Pflichtplatz nachrückt, bekommt automatisch einen freien Platz. Sobald Tickets vergeben sind, ist die Bestuhlung gesperrt und nur eine Kopie änderbar. Stehplätze zählen zur Teilnehmerzahl. Bei Pflichtplatz darf das Event nicht mehr Teilnehmer erlauben, als der Plan Plätze hat.

- ✅ 7.1 Backend: Plätze eines Events lesen, halten, buchen und freigeben, ohne Doppelbelegung
- ✅ 7.2 Bestuhlung nach dem ersten vergebenen Platz sperren, auch gegen das Löschen von Venue, Raum und Site
- ✅ 7.3 Endpunkte im Portal: Sitzplan mit Belegung, Plätze halten und freigeben.
- ✅ 7.4 Formular im Portal und in der Admin-App: „Offen“, „Tickets“ oder „Tickets + Plätze“ mit Platzwahl optional oder Pflicht. Die Bestuhlung steht jetzt im Schritt „Sonstiges“
- ✅ 7.5 Platzwahl beim Buchen mit Sitzplan, freier Platzwahl und Stehplatz
  - ✅ Portal
  - ✅ Freigabeseite, für Gäste ohne Konto nach dem Absenden 30 Minuten gehalten
- ✅ 7.6 Platz auf dem Ticket (Portal, PDF, Mail, Rückgabeseite), beim Einlass und in „Tickets & Einlass“ samt CSV und Belegung je Block
- ✅ 7.7 Plätze vorreservieren: Gruppen anlegen, Plätze oder ganze Reihen vergeben, automatisch verteilen, Tickets an eine Kontaktperson ausstellen
- ✅ 7.8 Editor
  - ✅ Schnelleingabe der Reihen wie „5-5-4-3-3“
  - ✅ Bühne einzeichnen: Blockart `STAGE` mit `width`/`height`, ohne Plätze

**Zu klären**

- Im Design wird der Plan für das Event kopiert, bei uns wird er nach der ersten Buchung gesperrt. Es bleibt beim Sperren, solange du nichts anderes sagst.

## Phase 8: Gruppen, Termine und Rückmeldungen ✅

Design: Gruppen, Gruppe (Bauhelfer), Gruppe verwalten, Termin anlegen & einladen, E-Mail an die Gruppe.

**Schon da:** Gruppen haben schon die Arten `HOME`, `TEAM` und `KIDS`. Mitglieder, Rollen, Zuständigkeiten, Neuigkeiten, Links, Chats und Raumbuchung funktionieren unabhängig von der Art. Das Portal zeigt bisher nur Hauskreise.

- ✅ 8.1 Gruppen einer Site zuordnen, Rollen `group.read` und `group.manage` wirksam machen
  - ✅ Datenmodell, Rechte, Suche und Endpunkte im Backend
  - ✅ Zuordnung im Backoffice auf der Seite „Sites“
- ✅ 8.2 Portal-Seiten für Gruppen
  - ✅ Übersicht „Gruppen“ mit Suche und Beitrittsanfrage, Menüpunkt auch ohne Keycloak-Rolle
  - ✅ Detailseite und Mitgliederliste
  - ✅ Verwaltung: Gruppe gründen und bearbeiten, Anfragen und Rollen, auch mit der Rolle `group.manage`
  - ✅ Beitritt per Einladungslink (ein Link je Gruppe, 14 Tage gültig)
- ✅ 8.3 Datenmodell für Termine einer Gruppe: Titel, Zeit, Ort oder Raum, gesuchte Helfer, Frist
- ✅ 8.4 Einladung und Rückmeldung im Backend: Zusagen, Absagen, auf Wunsch „Wenn es sein muss“
- ✅ 8.5 Endpunkte und Portal
  - ✅ Endpunkte: Termine anlegen, ändern und absagen, Einladungen beantworten, Rückmeldungen ansehen
  - ✅ Portal: Termin anlegen, Einladungen beantworten, Rückmeldungen ansehen
  - ✅ Mails: Einladung, Verschiebung und Absage, Offene erinnern
- ✅ 8.6 Erinnerungen je Zusage (2 Stunden, 1 Tag, 1 Woche vorher)
- ✅ 8.7 E-Mail an die Gruppe oder einen Teil davon (zugesagt, ohne Antwort)
  - ✅ Versand direkt aus der App, Antworten gehen an den Absender
  - ✅ Anhänge

**Zu klären**

- „Push aufs Handy“ gibt es noch nicht. Zuerst nur App und Mail?

## Phase 9: Kinder & Jugend, Mitarbeiterplan 🟡

Design: Kinder & Jugend, Mitarbeiterplan Kindergottesdienst, Musikteam Kindergottesdienst. Baut auf Phase 8 auf.

- ✅ 9.1 Altersgruppen und Sonntage
  - ✅ Datenmodell und Backend: Alter, Raum, Aufgaben, Sonntage mit Gottesdiensten, Thema, Ausfall, Anzahl der Kinder
  - ✅ Portal: Menüpunkt „Kinder & Jugend“, Übersicht, Plan mit Tagesansicht, Termine planen, Altersgruppe einrichten, Link auf der Gruppenseite
- 🟡 9.2 Mitarbeiterplan
  - ✅ Abfrage über alle Gottesdienste auf einer Seite (wie Doodle) mit Ja, Wenn es sein muss oder Nein, eine Sammelmail, Ergebnis als Tabelle, Offene erinnern
  - ✅ Einteilung mit Aufgabe, als Person oder freier Name mit Anzahl
  - ✅ Mail an Eingeteilte auf Knopfdruck und Erinnerung zwei Tage vorher
  - ⬜ Abwesenheiten
- ✅ 9.3 Übersicht: Besetzung der nächsten vier Wochen über alle Altersgruppen, Hinweis auf Lücken
- ✅ 9.4 Themen und Links
  - ✅ Linksammlung an der Gruppe mit Überschriften, Beschreibung und Reihenfolge
  - ✅ Themen je Altersgruppe und zusätzliche Links je Kigo
- 9.5 entfällt: Führungszeugnisse verwaltet das Büro, nicht die App
- ⬜ 9.6 Musikteam: Lieder für den Sonntag, Statistik, Nachricht ans Team (braucht 10.3)

**Entschieden**

- Führungszeugnisse kommen gar nicht in die App.
- Kinder werden nicht einzeln erfasst, nur die Anzahl.

## Phase 10: Lobpreis, Lieder und Ablauf ⬜

Design: Lobpreis, Lobpreis – Ablauf, Lieder & Material. Baut auf Phase 8 auf.

- ⬜ 10.1 Bands und Teams als Gruppen, Instrumente als Zuständigkeiten
- ⬜ 10.2 Einsatz planen: ganzes Team anfragen, Lücken zeigen, Ersatz anfragen, Proben
- ⬜ 10.3 Lieder: Titel, Autor, Tonart, Taktart, Tempo, Schlagworte, zuletzt gesungen
- ⬜ 10.4 Ablauf eines Gottesdienstes mit Liedern und Programmpunkten
- ⬜ 10.5 Dateien: Noten, Akkorde, Aufnahmen, Folien
- ⬜ 10.6 Ausgabe als PDF, Export für Musiker-Apps, Statistik der gesungenen Lieder

**Zu klären**

- Das Design legt alle Dateien in eine Nextcloud. Gibt es eine, und dürfen wir darauf zugreifen? Bis dahin reichen Links wie bei den Hauskreisen.
- Welche Musiker-App ist gemeint?
- Liedtexte und Noten sind oft geschützt. Vorschlag: nur Angaben zum Lied speichern, keine Texte.

## Phase 11: Schwarzes Brett ⬜

Design: Schwarzes Brett, Inserat aufgeben, Inserat offen, Meine Inserate, Inserate freigeben, ablehnen mit Grund. Unabhängig von den anderen Phasen.

**Als Vorbild nutzbar:** Freigabe mit Grund, Ablauf nach Frist und Benachrichtigungen aus der Raumbuchung.

- ⬜ 11.1 Datenmodell: Art, Titel, Beschreibung, Preis, Stadtteil, Bilder, Laufzeit, Status
- ⬜ 11.2 Backend mit Freigabe, Ablehnung mit Grund und Ablauf nach 30 Tagen
- ⬜ 11.3 Endpunkte und eigenes Modul
- ⬜ 11.4 Portal: Übersicht mit Suche und Kategorien, Inserat aufgeben, Meine Inserate
- ⬜ 11.5 Freigaben, möglichst auf einer Seite mit den Raumfreigaben
- ⬜ 11.6 Kontakt über Open Event ohne sichtbare E-Mail-Adresse, Inserat melden

**Zu klären**

- Wer gibt frei: eine Rolle an der Site oder eine Rolle für die ganze Gemeinde?

## Phase 12: Restliche Abweichungen vom Design ⬜

| Nr. | Bereich | Was fehlt |
|---|---|---|
| 12.1 | Event anlegen | Veröffentlichen als Hauskreis statt als Person |
| 12.2 | Meine Anmeldungen | Knopf „Abmelden“, Kennzeichen „Bestätigt“ oder „Angefragt“ |
| 12.3 | Teilnehmer | Grund beim Entfernen, Wahl „per E-Mail informieren“ |
| 12.4 | Nachricht senden | Vorlage „Änderung“ |
| 12.5 | Plakat | Formate A4, A5 und Quadrat |
| 12.6 | Adressen | eigene Bezeichnung wie „Zuhause“ |
| 12.7 | Kein Zugriff | Knopf „Problem melden“ |
| 12.8 | Hauskreise | Dateien und öffentliche Links für Besucher (heute nur Links für Mitglieder) |

## Später, nach Phase 12

- ⬜ **Wichtig:** Dateien aus Nextcloud, zuerst nur als Freigabe-Link, zum Beispiel in der E-Mail an die Gruppe.
- ⬜ „In Wallet speichern“ für Tickets. Braucht Zertifikate von Apple und Google.

## Bekannte Lücken im Bestand

- ⬜ Wird ein Venue gelöscht, bleibt die Raumbuchung bestehen.
- ⬜ Beim Löschen eines benutzten Venues oder einer benutzten Bestuhlung gibt es keine Warnung, solange noch keine Plätze vergeben sind.
- ⬜ Zeiten für Auf- und Abbau fehlen.
- ⬜ Ein Event mit Venue lässt sich nicht in die Vergangenheit verschieben.
- ⬜ Gäste ohne Konto können ihre Anmeldung nicht ändern. Absagen geht nur bei Events mit Tickets, über den Link in der Mail.
- ⬜ Gleichzeitige Anmeldungen sind nicht gegen Überbuchung gesperrt.
- ⬜ Wer seine Anmeldung über die freien Plätze hinaus vergrößert, rutscht ganz auf die Warteliste und verliert seine Tickets.

## Vor dem nächsten Ausrollen

- ⬜ V1, V3 und V4 wurden geändert. Bestehende Datenbanken müssen neu aufgebaut oder von Hand angepasst werden.
- ⬜ In Keycloak die Rollen `group.read`, `group.admin` und `site.admin` anlegen
- ⬜ Mailvorlagen für Hauskreise und Raumbuchung im Backoffice anlegen
- ⬜ Suchindizes für Events, Gruppen und Mitglieder neu aufbauen
- ⬜ Der Scanner braucht HTTPS, sonst gibt der Browser die Kamera nicht frei.

## Alle Seiten aus dem Design

| Seite im Design | Phase | Stand |
|---|---|---|
| Entdecken (Liste, Kacheln, Kalender, Karte, Filter, leer) | 1 | ✅ |
| Details: Besucher, angemeldet, Veranstalter mit Menü | 1 | ✅ |
| Teilnehmen, Teilnahme absagen | 1 | ✅ |
| Meine Anmeldungen | 1, 12 | 🟡 |
| Merkliste, Meine Angebote | 1 | ✅ |
| Neue Veranstaltung, Schritte 1 bis 4 | 1, 7, 12 | 🟡 |
| Veranstaltung bearbeiten, kopieren, absagen, löschen | 1 | ✅ |
| Teilnehmer verwalten, anpassen, entfernen | 1, 12 | 🟡 |
| Nachricht an Teilnehmer | 1, 12 | 🟡 |
| Teilen: Link & QR | 1 | ✅ |
| Teilen: Plakat | 1, 12 | 🟡 |
| Finder, Finder anlegen | 1 | ✅ |
| Adressen, anlegen, bearbeiten, löschen | 1, 12 | 🟡 |
| Benutzerprofil, Benutzermenü | 1 | ✅ |
| Benachrichtigungen, Hinweise | 1 | ✅ |
| Feedback, Datenschutz, Seite nicht gefunden, Tour | 1 | ✅ |
| Kein Zugriff | 1, 12 | 🟡 |
| Hauskreise, Karte, bearbeiten, Verantwortliche, Mitglieder | 2 | ✅ |
| Hauskreis – Besucher | 2, 12 | 🟡 |
| E-Mail an den Hauskreis | 2, 8 | ✅ direkt aus der App |
| Sitzplan bearbeiten | 5, 7 | 🟡 |
| Details mit Tickets | 6 | 🟡 |
| Tickets buchen, Schritte 1 bis 3 | 6, 7 | 🟡 |
| Meine Tickets, Tickets absagen | 6 | 🟡 PDF, Wallet und Platz fehlen |
| Einlass | 6, 7 | 🟡 nur der Platz fehlt |
| Tickets & Einlass | 6, 7 | 🟡 Belegung je Block fehlt |
| Plätze vorreservieren | 7 | ✅ |
| Gruppen, Gruppe, Gruppe verwalten | 8 | ✅ |
| Termin anlegen & einladen, E-Mail an die Gruppe | 8 | 🟡 Nextcloud und Push fehlen |
| Kinder & Jugend, Mitarbeiterplan | 9 | 🟡 Abwesenheiten und Musikteam fehlen |
| Musikteam Kindergottesdienst | 9 | ⬜ |
| Lobpreis, Ablauf, Lieder & Material | 10 | ⬜ |
| Schwarzes Brett, Inserat aufgeben, Inserat offen, Meine Inserate | 11 | ⬜ |
| Inserate freigeben, ablehnen | 11 | ⬜ |
