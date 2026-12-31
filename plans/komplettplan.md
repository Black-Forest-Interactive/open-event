# Komplettplan Open Event

Stand: 30.12.2026. Grundlage ist das Claude Design „Open Event im Black Forest Design“ mit den Bereichen Desktop, Zustände und Tour, Handy und Dunkel.
Dieser Plan zeigt, was das Design verlangt, was davon fertig ist und was fehlt. Die Einzelheiten zu erledigten Schritten stehen in `PLAN.md`.

**Zeichen:** ✅ fertig · 🟡 teilweise fertig · ⬜ offen · ➖ bewusst nicht vorgesehen

## Übersicht

| Phase | Thema | Stand | Was noch fehlt |
|---|---|---|---|
| 1 | Portal im neuen Design | ✅ | – |
| 2 | Hauskreise | ✅ | – |
| 3 | Core in Schichten, Module, Menü | ✅ | – |
| 4 | Sites, Berechtigungen, Räume, Raumbuchung | ✅ | Gruppen je Site (Phase 8) |
| 5 | Venues, Bestuhlung, Event am Venue | ✅ | – |
| 6 | Tickets und Einlass | ✅ | – |
| 7 | Sitzplätze | ✅ | – |
| 8 | Gruppen, Termine und Rückmeldungen | ✅ | – |
| 9 | Kinder & Jugend, Mitarbeiterplan | ✅ | |
| 10 | Lobpreis, Lieder und Ablauf | ✅ | |
| 11 | Schwarzes Brett | ✅ | – |
| 12 | Restliche Abweichungen vom Design | ✅ | – |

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

**Schon entschieden:** Es bleibt bei App und Mail. Push aufs Handy wird nicht gebraucht.

## Phase 9: Kinder & Jugend, Mitarbeiterplan ✅

Design: Kinder & Jugend, Mitarbeiterplan Kindergottesdienst, Musikteam Kindergottesdienst. Baut auf Phase 8 auf.

- ✅ 9.1 Altersgruppen und Sonntage
  - ✅ Datenmodell und Backend: Alter, Raum, Aufgaben, Sonntage mit Gottesdiensten, Thema, Ausfall, Anzahl der Kinder
  - ✅ Portal: Menüpunkt „Kinder & Jugend“, Übersicht, Plan mit Tagesansicht, Termine planen, Altersgruppe einrichten, Link auf der Gruppenseite
- ✅ 9.2 Mitarbeiterplan
  - ✅ Abfrage über alle Gottesdienste auf einer Seite (wie Doodle) mit Ja, Wenn es sein muss oder Nein, eine Sammelmail, Ergebnis als Tabelle, Offene erinnern
  - ✅ Dieselbe Abfrage ohne Login in der External App über den persönlichen Link in der Mail
  - ✅ Einteilung mit Aufgabe, als Person oder freier Name mit Anzahl
  - ✅ Mail an Eingeteilte auf Knopfdruck und Erinnerung zwei Tage vorher
  - ✅ Abwesenheiten je Person: keine Erinnerungen in dieser Zeit, Kennzeichnung in Abfrage und Einteilung
- ✅ 9.3 Übersicht: Besetzung der nächsten vier Wochen über alle Altersgruppen, Hinweis auf Lücken
- ✅ 9.4 Themen und Links
  - ✅ Linksammlung an der Gruppe mit Überschriften, Beschreibung und Reihenfolge
  - ✅ Themen je Altersgruppe und zusätzliche Links je Kigo
- 9.5 entfällt: Führungszeugnisse verwaltet das Büro, nicht die App
- ✅ 9.6 Musikteam: Lieder für den Sonntag, Statistik, Nachricht ans Team
  - ✅ Das Musikteam ist eine normale Gruppe vom Typ Team, je Site wird festgelegt, welche
  - ✅ Lieder je Sonntag für alle Altersgruppen, Vorschläge aus „Lieder & Material“, Statistik der letzten 6 Monate
  - ✅ E-Mail ans Team per Knopf oder automatisch zur eingestellten Zeit (anfangs aus), „Text kopieren“ für den Gruppenchat

**Entschieden**

- Führungszeugnisse kommen gar nicht in die App.
- Kinder werden nicht einzeln erfasst, nur die Anzahl.

## Phase 10: Lobpreis, Lieder und Ablauf ✅

Design: Lobpreis, Lobpreis – Ablauf, Lieder & Material. Baut auf Phase 8 auf.

- ✅ 10.1 Bands und Teams als Gruppen, Instrumente als Zuständigkeiten, Besetzung je Team (welche Aufgabe wie oft)
  - ✅ Datenmodell und Backend
  - ✅ Portal: Aufgaben mit Anzahl auf der Seite der Gruppe
- ✅ 10.2 Einsatz planen
  - ✅ Termine haben eine Art: Termin, Einsatz oder Probe
  - ✅ Backend: Mitglieder mit genau einer passenden Aufgabe werden eingetragen, sonst wählt die Leitung. Besetzt ist erst mit der Zusage
  - ✅ Portal: Besetzung und Lücken am Termin, die Leitung teilt ein, betroffene Personen bekommen automatisch eine E-Mail
  - ✅ Persönlicher Link in jeder Termin-Mail: Termin und eigene Aufgabe ansehen, zu- oder absagen, ohne Login in der External App
  - ✅ Ablauf mit Liedern und Links hinter dem persönlichen Link
  - ✅ Übersicht „Einsätze“ über alle Teams mit einer Besetzung (im Design „Lobpreis“)
- ✅ 10.3 Lieder: Titel und Autor, alles andere freiwillig (Tonart, Taktart, Tempo, Schlagworte, Links). Seite „Lieder & Material“ im Portal mit „zuletzt gesungen“.
- ✅ 10.4 Ablauf eines Gottesdienstes mit Liedern und Programmpunkten: eigene Seite im Portal, erreichbar über den Einsatz der Gruppe. Der Ablauf gehört zum Gottesdienst, mehrere Teams nutzen denselben
- ✅ 10.5 Links auf Noten, Akkorde, Aufnahmen und Folien in der Nextcloud: am Lied, als Ordner je Site auf „Lieder & Material“ und aus der Linksammlung in der E-Mail an die Gruppe. Es sind nur Links, die App greift nicht selbst auf die Nextcloud zu
- ✅ 10.6 Ablauf als PDF und Statistik der gesungenen Lieder
- ✅ 10.7 Minutenprogramm für den ganzen Gottesdienst (nicht im Design)
  - ✅ Backend: Gottesdienst je Site mit Thema, Besonderem, Opfer und Zuständigen, Vorlauf mit festen Uhrzeiten, Programm mit Minuten und Technik. Die Uhrzeiten rechnet die App
  - ✅ Dauer am Lied, wird beim Hinzufügen übernommen
  - ✅ Ausgabe als Excel und Versand per E-Mail an die Empfänger der Site, von Hand oder automatisch zur eingestellten Zeit
  - ✅ Portal: Übersicht der Gottesdienste, Anlegen (auch mit einem früheren als Vorlage), Eckdaten, Excel, Versand und Einstellungen

**Entschieden**

- Lobpreis, Kinder & Jugend und Gottesdienste sind ein eigenes Modul (`worship`), das sich im Backoffice unter „Module & Menü“ ausschalten lässt. Daten bleiben dabei erhalten.
- Die App speichert grundsätzlich keine Dateien, die liegen in der Nextcloud. Die App merkt sich nur Links.
- Liedtexte und Noten werden nicht gespeichert.
- Lieder gehören zu einer Site. Ansehen und Verwalten geht über die Berechtigungs-Sets der Site (`song.read`, `song.manage`).
- Der Ablauf hängt am Gottesdienst, die Einsätze der Teams verweisen darauf. Proben bekommen keinen Ablauf.
- Das Portal ist das Werkzeug der Leitung. Die Mitglieder arbeiten weitgehend per E-Mail und in der External App über persönliche Links.
- Einladungen zu Terminen haben Freitext und die Knöpfe Dabei, Vielleicht und Nicht dabei. Wer den Termin anlegt, bekommt die Mail ebenfalls.
- Die Leitung nimmt Personen mit Name und E-Mail in die Gruppe auf, auch ohne Konto. Beim ersten Login mit bestätigter E-Mail wird das Konto verknüpft.
- Organisatorisches wie Besetzung, Vertretung und Zuständige ist immer freiwillig, nichts davon hält das Planen auf. Vieles davon klären die Teams per WhatsApp.
- „Zuletzt gesungen“ wird aus vergangenen, nicht abgesagten Gottesdiensten berechnet und nicht gespeichert.
- Ein Lied, das in einem Ablauf steht oder für den Kindergottesdienst gewählt ist, lässt sich nicht löschen.
- Den Export für Musiker-Apps gibt es erst einmal nicht, die Teams nutzen keine.

## Phase 11: Schwarzes Brett ✅

Design: Schwarzes Brett, Inserat aufgeben, Inserat offen, Meine Inserate, Inserate freigeben, ablehnen mit Grund. Eigenes Modul, im Backoffice abschaltbar.

- ✅ 11.1 Datenmodell: Site, Art, Kategorie, Titel, Beschreibung, Preis, Stadtteil, Telefon, Laufzeit, Status
- ✅ 11.2 Freigabe, Ablehnung mit Grund und Ablauf nach 30 Tagen. Wer ein Inserat ändert, reicht es neu ein
- ✅ 11.3 Endpunkte und eigenes Modul
- ✅ 11.4 Portal: Übersicht mit Suche und Kategorien, Inserat aufgeben, Meine Inserate
- ✅ 11.5 Freigaben auf einer eigenen Seite, getrennt von den Raumfreigaben
- ✅ 11.6 Kontakt über Open Event ohne sichtbare E-Mail-Adresse, Inserat melden

**So umgesetzt**

- Jedes Inserat gehört zu einer Site. Freigeben darf, wer dort die Rolle `notice.manage` hat. Lesen können alle das ganze Brett, bei mehreren Sites mit Filter.
- Inserate archivierter Sites sind nicht mehr sichtbar. Wird eine Site gelöscht, verschwinden ihre Inserate.
- Nicht bestätigte Konten sehen weder Name noch Telefon und können keine Nachricht schreiben. Inserate aufgeben können sie.
- Gemeldete Inserate bleiben sichtbar, bis das Gemeindebüro entscheidet.

**Schon entschieden:** Keine Bilder und kein „Merken“, anders als im Design.

## Phase 12: Restliche Abweichungen vom Design ✅

| Nr. | Bereich | Umgesetzt |
|---|---|---|
| 12.1 | Event anlegen | ✅ Veranstalter ist man selbst oder eine Gruppe, die man leitet. Auf der Event-Seite änderbar. Kontakt bleibt die Person |
| 12.2 | Meine Anmeldungen | ✅ „Bestätigt“, „Angefragt“ oder „Warteliste“ und Knopf „Abmelden“. Bei Tickets führt der Knopf weiter zu den Tickets |
| 12.3 | Teilnehmer | ✅ Grund beim Entfernen, Wahl „per E-Mail informieren“ |
| 12.4 | Nachricht senden | ✅ Vorlage „Änderung“ |
| 12.5 | Plakat | ✅ A4 und A5 als PDF, Quadrat als Bild |
| 12.6 | Adressen | ✅ eigene Bezeichnung, freiwillig |
| 12.7 | Kein Zugriff | ✅ Knopf „Problem melden“ |
| 12.8 | Hauskreise | ✅ Leitung gibt einzelne Links für Besucher frei. Besucher sehen außerdem Veranstaltungen der Gruppe. Dateien nur als Link |

## Später, nach Phase 12

- ⬜ Dateien direkt in der Nextcloud auswählen. Bis dahin werden Freigabe-Links eingetragen (10.5).
- ⬜ Idee: Export des Ablaufs für Musiker-Apps, falls die Teams einmal eine nutzen.
- ⬜ „In Wallet speichern“ für Tickets. Braucht Zertifikate von Apple und Google.
- ⬜ Ersatz aus anderen Gruppen anfragen (aus 10.2). Erst wieder überlegen, wenn es Open Event als eigene App gibt.

## Bekannte Lücken im Bestand

- 🟡 Konten prüfen: Registrieren kann sich jeder, deshalb sehen neue Konten persönliche Daten erst nach einer Bestätigung.
  - ✅ Status am Konto: neu, bestätigt, inaktiv, gesperrt. Ohne bestätigte E-Mail in Keycloak kein Zugriff
  - ✅ Liste „Konten prüfen“ im Backoffice, bestätigen und sperren
  - ✅ Bestätigte Leitungen bestätigen mit, wenn sie jemanden in eine Gruppe mit Site aufnehmen
  - ✅ Straße, Hausnummer und Kartenpunkt bei Events nur für bestätigte Konten, auch in Mails, Kalender und Ticket
  - ✅ Der Veranstalter gibt per Mail oder im Portal an, ob er eine neue Person kennt. Die Frage entfällt, sobald das Konto bestätigt ist
  - ✅ Sperren mit Grund und Notiz, beides nur im Backoffice sichtbar
  - ✅ Sperre an Keycloak weitergeben; Name, E-Mail und Gruppen im Backoffice direkt in Keycloak ändern
  - ✅ QR-Code vor Ort als Aushang je Site. Ein Scan ist nur ein Hinweis bei „Konten prüfen“, bestätigt wird von Hand
- ✅ Backoffice mit dem Black Forest Design System überarbeiten.
  - ✅ Rahmen für alle Seiten: Menü mit Abschnitten und Zähler für neue Konten, dunkler Seitenkopf, helle Tabellenköpfe
  - ✅ Übersicht als Startseite mit offenen Aufgaben, letzten Änderungen und Schnellzugriff
  - ✅ „Konten prüfen“ mit Liste und Details nebeneinander, Suche und Anzahl je Status
  - ✅ „Sites“ mit Reitern für Stammdaten, Räume, Gruppen, Berechtigungen und QR-Code
  - ✅ Benutzerliste mit Name und E-Mail in einer Spalte, Aktionen im Menü je Zeile
  - ✅ Veranstaltungen mit eigener Seite zum Bearbeiten, Benutzerprofil, Teilnehmer ohne Dialoge
  - ✅ Kategorien, Zielgruppen, Einstellungen, Suche, Cache, Mails und Protokolle
  - ✅ Fehler und Feedback mit Liste und Details nebeneinander
  - ✅ Konten lassen sich löschen, solange nichts mehr an ihnen hängt
- ✅ Wird ein Venue gelöscht, werden die Raumbuchungen kommender Events storniert
- ✅ Beim Löschen eines Venues oder Layouts steht dabei, wie viele kommende Events es nutzen
- ✅ Zeiten für Auf- und Abbau: Der Raum wird entsprechend länger gebucht
- ✅ Ein Event mit Venue lässt sich in die Vergangenheit verschieben, ein laufendes verlängern
- ✅ Gäste ohne Konto ändern ihre Anmeldung oder sagen ab, über den Link in der Mail. Bei Events mit Tickets können sie nur Tickets zurückgeben
- ✅ Gleichzeitige Anmeldungen laufen nacheinander, der letzte Platz wird nur einmal vergeben. Das gilt, solange das Backend nur einmal läuft
- ✅ Wer mehr Plätze will, als frei sind, behält seine bisherige Anmeldung und bekommt einen Hinweis

## Vor dem nächsten Ausrollen

- ⬜ In Keycloak einen eigenen Client mit Service-Account für das Backoffice anlegen, siehe PLAN.md „Keycloak im Backoffice“
- ⬜ V1, V3 und V4 wurden geändert. Bestehende Datenbanken müssen neu aufgebaut oder von Hand angepasst werden.
- ⬜ In Keycloak die Rollen `group.read`, `group.admin` und `site.admin` anlegen
- ⬜ Mailvorlagen für Hauskreise und Raumbuchung im Backoffice anlegen
- ⬜ Mailvorlagen `registration.participant.accepted` und `.waitlist` aktualisieren, sie enthalten jetzt den Link zum Ändern (`content.changeLink`)
- ⬜ Mailvorlagen `notice.requested`, `.published`, `.rejected`, `.expired` und `.reported` anlegen, `registration.participant.declined` aktualisieren
- ⬜ Die Rolle `notice.manage` je Site in ein Berechtigungs-Set aufnehmen, sonst gibt dort niemand Inserate frei
- ⬜ Suchindizes für Events, Gruppen und Mitglieder neu aufbauen
- ⬜ Der Scanner braucht HTTPS, sonst gibt der Browser die Kamera nicht frei.

## Alle Seiten aus dem Design

| Seite im Design | Phase | Stand |
|---|---|---|
| Entdecken (Liste, Kacheln, Kalender, Karte, Filter, leer) | 1 | ✅ |
| Details: Besucher, angemeldet, Veranstalter mit Menü | 1 | ✅ |
| Teilnehmen, Teilnahme absagen | 1 | ✅ |
| Meine Anmeldungen | 1, 12 | ✅ |
| Merkliste, Meine Angebote | 1 | ✅ |
| Neue Veranstaltung, Schritte 1 bis 4 | 1, 7, 12 | ✅ |
| Veranstaltung bearbeiten, kopieren, absagen, löschen | 1 | ✅ |
| Teilnehmer verwalten, anpassen, entfernen | 1, 12 | ✅ |
| Nachricht an Teilnehmer | 1, 12 | ✅ |
| Teilen: Link & QR | 1 | ✅ |
| Teilen: Plakat | 1, 12 | ✅ |
| Finder, Finder anlegen | 1 | ✅ |
| Adressen, anlegen, bearbeiten, löschen | 1, 12 | ✅ |
| Benutzerprofil, Benutzermenü | 1 | ✅ |
| Benachrichtigungen, Hinweise | 1 | ✅ |
| Feedback, Datenschutz, Seite nicht gefunden, Tour | 1 | ✅ |
| Kein Zugriff | 1, 12 | ✅ |
| Hauskreise, Karte, bearbeiten, Verantwortliche, Mitglieder | 2 | ✅ |
| Hauskreis – Besucher | 2, 12 | ✅ |
| E-Mail an den Hauskreis | 2, 8 | ✅ direkt aus der App |
| Sitzplan bearbeiten | 5, 7 | 🟡 |
| Details mit Tickets | 6 | 🟡 |
| Tickets buchen, Schritte 1 bis 3 | 6, 7 | 🟡 |
| Meine Tickets, Tickets absagen | 6 | 🟡 PDF, Wallet und Platz fehlen |
| Einlass | 6, 7 | 🟡 nur der Platz fehlt |
| Tickets & Einlass | 6, 7 | 🟡 Belegung je Block fehlt |
| Plätze vorreservieren | 7 | ✅ |
| Gruppen, Gruppe, Gruppe verwalten | 8 | ✅ |
| Termin anlegen & einladen, E-Mail an die Gruppe | 8 | ✅ |
| Kinder & Jugend, Mitarbeiterplan | 9 | ✅ |
| Musikteam Kindergottesdienst | 9 | ✅ |
| Lobpreis, Ablauf, Lieder & Material | 10 | ✅ |
| Schwarzes Brett, Inserat aufgeben, Inserat offen, Meine Inserate | 11 | ✅ |
| Inserate freigeben, ablehnen | 11 | ✅ |
