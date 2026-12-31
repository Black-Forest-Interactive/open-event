# Open Event Design Integration — Status

Tracks implementation of the Claude Design handoff ("Open Event" prototype) into `frontend/apps/portal-app`.
Full approved spec: `/home/oli.e/.claude/plans/fetch-this-design-file-linear-clover.md` (Phase 1).
Source design files: `/tmp/design-fetch/open-house/project/` (`Open Event.html`, `app/app.jsx`, `app/data.jsx`, `app/ui.jsx`).

**Hard constraints (still in force):**
- Do **not** redesign `AppFooterComponent` (`frontend/libs/ui/src/lib/layout/app-footer/`) as part of the visual
  overhaul — it already matched the design in Phase 1. Targeted non-redesign bug fixes (e.g. the dark-mode token fix
  in task 23) are fine.
- App shell (toolbar/sidenav) already matches the design — no changes needed there.
- Reuse the existing backend wherever possible; add only minimal stubs for missing data.

---

## Done

### 1. Shared UI primitives (`frontend/libs/ui/src/lib/`)
- `theme/theme.scss` — added `--ev-ok/mid/warn/danger/on-danger` availability tokens to both `html` and `html.dark` blocks.
- `theme/base.scss` — added `--color-secondary*` mappings to `@theme inline` (needed for `lib-avatar`).
- `category/category-style.ts` (NEW) — `getCategoryStyle(name)`: hue + Material Symbols icon lookup per category, hash fallback for unmapped names.
- `category/category-chip/` (NEW) — `lib-category-chip`, renders `.catchip` pill with OKLCH hue-tinted background, dark-mode variant via `:host-context(.dark)`.
- `avatar/` (NEW) — `lib-avatar`, initials circle (`bg-secondary`/`text-on-secondary`), sizes sm/md/lg.
- `registration/registration-status/` (REWRITTEN) — new `.status` bar with `level` (`ok|mid|low|full`), color-coded fill + pulsing dot on low availability. Kept existing `data`/`entry`/`public` input setters. **Removed the `vertical` input** (see "Known breakages" below).

### 2. Backend stub: category filter
- `backend/.../search/api/EventSearchRequest.kt` — added `categories: Set<String> = emptySet()`.
- `backend/.../search/event/EventSearchQueryBuilder.kt` — added `terms()` filter on `categories` when non-empty.
- `frontend/libs/core/src/lib/search/search.api.ts` — `EventSearchRequest` class + `defaultEventSearchRequest()` extended with `categories: string[] = []`.

### 3. Events board service (`event-board.service.ts`)
- Added `layout` signal (`'cards'|'rows'|'calendar'|'map'`, default `'cards'`) + `setLayout()`.
- Added `categoryFilter` signal (`Set<string>`) + `toggleCategory(name)`, wired into the `criteria` computed's `EventSearchRequest` (7th arg).
- `handlePreselectionChanged` reworked for the design's "when" pills: `any` (clears range), `today`, `weekend` (Sat+Sun of current week), `next_week`.
- `resetFilter()` now also clears `categoryFilter`.

### 4. Events board shell + filter
- `event-board.component.ts` / `.html` — local `mode` signal removed, layout driven by `service.layout()`. Header row: search field, result count, 4-way `mat-button-toggle-group` (cards/rows/calendar/map, icons `grid_view`/`view_list`/`calendar_month`/`map`), mobile filter icon button (badge = `activeFilterCount()`, opens `EventBoardFilterComponent` in a `MatBottomSheet` via `#filterSheet` template), "Veranstaltung erstellen" button (`matButton="filled"` `color="accent"`, `routerLink="./create"`). Active-filter chip row below the header (when/category/only-available chips with `close` icon to remove + "reset" chip), shown when `activeFilterCount() > 0`. `@switch (service.layout())` renders `EventBoardMapComponent` / `EventBoardCalendarComponent` / `EventBoardListComponent` (default). Desktop sidebar keeps `EventBoardFilterComponent` (hidden on mobile, `!mobileView()`).
- `event-board-filter.component.html` — restyled to design's `FilterControls` inside a single `mat-card`: "when" pill row (`whenOptions`, filled/outlined toggle via `selectWhen`/`isWhenActive`), category pill row (`lib-category-chip` per `CategoryService` category, ring highlight when active in `service.categoryFilter()`), "only available" `mat-slide-toggle`, and a `mat-accordion`/`mat-expansion-panel` "Erweitert" section holding the existing date-range picker + history/own/participating toggles (all preserved). "Reset filter" button at the bottom.

### 5. Event cards/rows
- NEW `event-card/` (`.ecard`) — `mat-card` with `routerLink`, category-hue-tinted media header (`mat-icon` from `getCategoryStyle`), category chips, title, short text, date/time + location meta rows, `lib-registration-status`, "Details ansehen" button.
- NEW `event-row/` (`.erow`) — compact horizontal `mat-card` variant: small hue-tinted icon tile, title + category chips, date/location meta, `lib-registration-status` (compact, hidden below `sm`), chevron.
- `event-board-list.component.html` rewritten — empty state restyled (`search_off` icon + title/subtitle), `@switch (service.layout())` renders a responsive grid of `EventCardComponent` (`cards`) or stacked `EventRowComponent` (`rows`); infinite-scroll (`ScrollNearEndDirective`) and "load more" button preserved. `event-board-list-entry/` deleted.

### 6. Map/calendar/table
- `event-board-map-popup/` (`EventBoardMapPopupComponent`) — restyled to `.evpop`: category chips row, bold title, time/owner/location meta rows (`text-on-surface-variant`, MD3 tokens — no more hardcoded `#e0e0e0`/`#555`/`#888`), `lib-registration-status` (compact), Details/Close buttons. SCSS reduced to `.evpop { font-family: inherit }`.
- `event-board-map/event-board-map.component.scss` — `.map-container` now has `border-radius: inherit; overflow: hidden;` so the Leaflet canvas respects the wrapping `mat-card`'s rounded corners. Leaflet/`markerClusterGroup`/CARTO tile setup unchanged. `.mapview` venue-grouped sidebar list **deferred to Phase 4** (not implemented).
- `event-board-calendar/` — wrapped `full-calendar` in a padded (`p-3`) div inside `mat-card`; added `:host` CSS variable overrides (`--fc-*`) mapping FullCalendar's theme to `--mat-sys-*` / `--ev-danger` tokens (border/button/today/event/now-indicator colors) so it adapts to light/dark MD3 themes. FullCalendar `dayGridMonth` view itself unchanged — full `.agenda` rebuild deferred to Phase 4.
- **`event-board-table/` deleted** entirely (component/html/scss) — no remaining references; `npx nx build portal-app --configuration=development` succeeds.

---

### 7. Event detail composition (task 7/10)
- `event-details-banner` → hero: category-tinted `.hero-placeholder` (OKLCH hue from `getCategoryStyle`) shown when no banner image is set, floating category chips (top-left via `CategoryChipComponent`), edit/upload overlay kept (restyled `matIconButton` + `mat-progress-bar`).
- NEW `event-fact-row/` — `.factrow`-style 3-card row (date, start–end time + duration in minutes, venue street/zip-city from `info().location`); venue card hidden when `!hasLocation()`. New i18n keys `event.detail.when`/`event.detail.minutes`.
- `event-details-info/` rewritten — `event-fact-row` at top, `<h1>` title + `shortText` lead, category chips via `CategoryChipComponent` + plain `#tag` pills, "about" block (`longText` via `[innerHTML]` with Tailwind `prose`/`prose-sm`, dark-mode `--tw-prose-*` overrides scoped to the component). Removed old owner/date header row (now in fact-row) and the unused `info().event.imageUrl` secondary image. New i18n keys `event.detail.about`/`event.detail.host`.
- NEW `event-host-block/` — `.organizer`-style block (`lib-avatar` + `AccountDisplayNamePipe` name + "Veranstalter"/`event.detail.host` label), `border-t` divider.
- `event-details.component.html` — main column is now a single `mat-card` containing `event-details-info` + `event-host-block`; `share-details` (if `canEdit() && share()`) is a separate card below. Aside column (`registration-details` booking card [still old rendering, task 8] + `event-details-location`) is `lg:sticky lg:top-3 lg:self-start`.
- `libs/ui/src/lib/theme/base.scss` — registered `@plugin "@tailwindcss/typography"` (dependency was already present, now wired up) for the `prose` classes used in the about section.

### 8. Guest list / participants / booking card / bookbar (task 8/10)
- **State ownership moved up**: `event-details.component.ts` now owns all registration-mutation logic (`participateSelf`/`editSelf`/`cancelSelf` + private `request*Self` + `handleParticipateResponse`, with a `registrationReloading` signal and `userParticipant` computed matching `info().registration?.participants` against `authService.getPrincipal()?.email`). This was moved out of `registration-details.component.ts` since both the booking card (desktop aside) and the new mobile `event-bookbar` are viewport-mutually-exclusive consumers of the same data + actions.
- NEW `event-guest-list/` (organizer, rendered inside the main info card when `canEdit()`): loads `RegistrationService.getDetails(registrationId)` via `resource()`, renders `.guestlist`-style rows (`lib-avatar`, name via `AccountDisplayNamePipe`, mailto/tel links, persons count, "seit"+timestamp, "Du" badge for the organizer's own entry via email match), separate waitlist section (reuses `registration.waitlist` divider pattern from the old participant list), "Alle anschreiben" (`mailto:?bcc=`) + "Exportieren" (CSV via `FileSaver.saveAs`, BOM-prefixed, `teilnehmer-{eventId}.csv`) text buttons, "Nur für dich als Veranstalter sichtbar" badge. New i18n keys `registration.guestlist.you`.
- NEW `event-participants-stack/` (attendee, rendered inside the main info card when `!canEdit() && registration()`): "you" row (avatar + name + size + "Angemeldet" badge, `bg-secondary-container`) if `userParticipant()` is set, plus an anonymized avatar stack (`.avstack-item`, OKLCH hue-cycled generic person icons, up to 6 + "+N" overflow) sized to total accepted persons. Empty state reuses `registration.empty`.
- `registration-details.component.ts/.html` rewritten as a "dumb" sticky booking card: `info = input.required<EventInfo>()`, `userParticipant = input<Participant|undefined>()`, `reloading = input(false)`, outputs `participate/edit/cancel`. Organizer variant: "Veranstalter" tag, big `taken/capacity Anmeldungen` count, `lib-registration-status`, "Bearbeiten" (`routerLink="/event/edit/{id}"`) + embedded `portal-event-action-export` icon button. Attendee variant: "Kostenlos" label, `lib-registration-status`, then either a "Angemeldet" confirmation pill + Edit/Cancel buttons, or a "Teilnehmen"/"Ausgebucht" primary button (disabled when full). New i18n keys `registration.organizer`/`registration.count`/`registration.free`.
- NEW `event-bookbar/` — `lg:hidden fixed bottom-0` bar, rendered when `registration()` is set. Organizer variant: `taken/capacity` + "Bearbeiten" button. Attendee variant: `lib-registration-status` (compact) + "Teilnehmen"/"Absagen"/"Ausgebucht" button. Same inputs/outputs as the booking card, wired to the same `event-details.component.ts` handlers.
- `event-details.component.html` — main card now also renders `event-guest-list`/`event-participants-stack` after `event-host-block`; aside booking card passes `[info]`/`[userParticipant]`/`[reloading]` + wires `(participate)/(edit)/(cancel)` to the parent; `event-bookbar` added as a sibling after the main `mat-card`. Content padding bumped to `pb-20 lg:pb-3` so the mobile bookbar doesn't overlap content.

### 9. Registration dialogs → bottom sheets (task 9/10)
- NEW shared util `libs/shared/src/lib/ics.ts` (`downloadIcs(event: IcsEvent)`, exported from `@open-event/shared`) — extracted from `event-details-location.component.ts`'s old `downloadICS()` (now a 4-line wrapper calling `downloadIcs({...})`). Takes a small structural type (`{title, longText, start, finish, location?}`) rather than `EventInfo`, since `libs/shared` cannot depend on `libs/core`.
- NEW `registration-participate-sheet/` (`portal-registration-participate-sheet`, `MatBottomSheet`) — replaces the old `registration-participate-dialog` (deleted) for the **self** participate/edit flow on the event-detail page only. Two-step UI: `'form'` (title from `data.titleKey` — reuses `registration.dialog.accept.title`/`registration.dialog.edit.title`, event name/time summary, persons stepper capped via `maxPersons` computed from `maxGuestAmount - taken + currentSize` (clamped 1-6), Confirm/Cancel) → `'success'` (checkmark, `registration.sheet.success.title/subtitle`, "Add to calendar" via `downloadIcs` reusing `location.action.calendar`, "Ok" via `action.ok` dismisses sheet with the `ParticipateResponse`).
- **Submission stays inside the sheet** via a `data.submit: (request: ParticipateRequest) => Observable<ParticipateResponse>` callback bound by the parent to `registrationService.addParticipant`/`changeParticipant` (with the registration id) — this lets the sheet show its own loading/success steps while `event-details.component.ts` keeps owning the `infoResource` update + toast via `handleParticipateResponse(response)` in `afterDismissed()`. `requestParticipateSelf`/`requestEditSelf` private methods removed (no longer needed).
- `registration-edit-dialog/` (old `MatDialog`) **kept as-is** — still used by `registration-moderation.component.ts` (organizer editing another participant's size, out of scope for Phase 1). Only `event-details.component.ts`'s self-edit flow was migrated to the new sheet.
- `registration-cancel-dialog` stays a `MatDialog` confirm — unchanged, no work needed.
- New i18n keys: `registration.sheet.subtitle/confirm/success.title/success.subtitle`. (`registration.sheet.persons` reuses existing `registration.peopleAmount`; success "add to calendar"/"done" buttons reuse `location.action.calendar`/`action.ok`.)

### 10. i18n + build verification (task 10/10)
- Verified all `| translate` keys used in `event/` and `registration/` directories exist in both `de.json`/`en.json`. Added missing keys discovered to be in "detail" scope (pre-existing, surfaced by the redesigned hero/header): `action.more`, `event.action.editBanner`, `event.message.uploading` (DE+EN). Left `event.admin.registration` (missing EN) and `registration.action.editParticipant`/`removeParticipant` (missing DE) alone — these belong to `registration-moderation.component.html`, the organizer admin table, which is untouched/out of Phase 1 scope.
- Fixed 2 `@angular-eslint/no-output-native` lint errors introduced in task 8: `cancel = output<void>()` collided with the native DOM `cancel` event in both `event-bookbar.component.ts` and `registration-details.component.ts`. Renamed to `cancelParticipation` in both components' `.ts`/`.html` (the `(click)="cancel.emit()"` bindings) and in the parent `event-details.component.html` bindings (`(cancelParticipation)="cancelSelf()"` on `portal-registration-details` and `portal-event-bookbar`).
- Remaining lint issues (`app.component.ts:35` non-null-assertion warning, `event-menu-item.ts:5` `no-unsafe-function-type`, `dashboard.component.ts:11` `enforce-module-boundaries`) verified via `git diff ee1d6f9` to be **pre-existing and unrelated** to this redesign (files untouched) — left as-is, out of scope.
- `npx nx lint portal-app` now passes (0 errors, only the 1 pre-existing warning). `npx nx build portal-app --configuration=development` succeeds (only the pre-existing Sass `@import "tailwindcss"` deprecation warning in `libs/ui/src/lib/theme/base.scss:60`).
- `npx nx serve portal-app` / interactive browser QA (board layouts/filters, detail page as organizer/attendee, registration sheet flow, dark mode) was **not performed** in this session — no browser tooling available. Build + lint verification only.

---

### 11. Phase 1 follow-up: card review ("Karten um die Events")
- **`event-details.component.html`** — removed the nested `mat-card appearance="outlined"` wrappers around the main-column content (`event-details-info` + `event-host-block` + guest-list/participants-stack, and `share-details`). These sections were already designed with their own `border-t border-outline-variant` dividers (one-card-with-sections pattern), so wrapping them in additional outlined cards inside the page-level `mat-card` produced a "card-in-card" double-border/background look. They now sit directly on the page-level card's surface, separated by their existing dividers. The aside column (booking card + location card) keeps its `appearance="outlined"` cards — those are genuinely standalone sidebar panels.
- **`share-details.component.html`** — added `border-t border-outline-variant` to its title row (was previously the top of its own `mat-card`, now flows directly after `event-guest-list`/`event-participants-stack` in the flattened main column).
- **`event-card`/`event-row`** (board `.ecard`/`.erow`) — changed from default `mat-card` appearance (always-on shadow) to `appearance="outlined"` (flat by default), and added `cursor: pointer` + hover state (`border-color: var(--mat-sys-primary)` + elevation shadow) in their `.scss`, since these cards are fully clickable (`routerLink`) but previously had no hover/clickable affordance.
- Verified via `npx nx build portal-app --configuration=development` (success) and `npx nx lint portal-app` (same 3 pre-existing issues as before, no new ones).
- **Not done / blocked**: full visual/browser QA of these changes — design source files (`/tmp/design-fetch/...`) were no longer available (ephemeral `/tmp`), and the full stack (Postgres + Keycloak) isn't running in this environment, so changes are code-reviewed but not pixel-verified.

---

### 12. Phase 2: Create/Edit event form

Full approved spec: `/home/oli.e/.claude/plans/fetch-this-design-file-linear-clover.md` (Phase 2). Reworked
`/event/create`, `/event/edit/:id`, `/event/copy/:id` (all share `lib-event-change`) into a single sectioned form
matching the design's `CreateEventSheet`/`EditEventSheet`. **Backend untouched.**

- **`libs/core/src/lib/address/address.api.ts`** — added optional `createAddress?(request: AddressChangeRequest):
  Observable<Address>` to `AddressReadAPI`, implemented by the portal-app pages (`event-create`/`event-edit`/`event-copy`)
  via their already-injected `AddressService.createAddress`.
- NEW `category/category-picker/` (`lib-category-picker`) — `.catopt` pill-grid, multi-select, `getCategoryStyle()`
  hue/icon, OKLCH selected state with dark-mode override.
- NEW `stepper-input/` (`lib-stepper-input`) — `.stepper` pill with `−`/value/`+` `matIconButton`s, `step`/`min` inputs.
- **Dropped stepper mode**: `EventChangeComponent`'s `mode` input removed, always renders `EventChangeSingleComponent`.
  Deleted unused `event-change-stepper/` and `event-change-upload/` (+ barrel exports) — cover-image editing already
  lives on the event-details hero from Phase 1.
- **`event-change.component.ts`** — un-hid `shortText` (removed from `hiddenFields`); added `submitLabel` input
  (default `action.submit`); on submit, if the location form is in "new address" mode with `saveAddress` checked, fires
  `addressReadAPI().createAddress?.(...)` and toasts via `address.message.saved`/`address.message.error`.
- **`event-change-single.component.ts/.html`** — restyled into 3 `<section>`s (`event.step.event/location/registration`
  headers, `.cesec__h`-style `border-b`), `submitLabel` input passed through; footer `matButton="text"` Cancel /
  `matButton="filled" color="accent"` Submit.
- **`event-change-general.component.html`** — start/end date and start/end time rows reflowed into
  `grid grid-cols-2 gap-3` (`.cefields2`). `shortText` field now visible (label/hint i18n keys added).
- **`event-change-location.component.ts/.html`** — added `addressMode` (`'saved'|'new'`) and `saveAddress` (bool)
  controls to `fg`. When saved addresses exist: `mat-button-toggle-group` (`event.form.address.saved/new`) +
  `mat-radio-group` of address cards (selecting one calls existing field-fill logic). "New" mode shows the manual
  street/nr/zip/city/country/additionalInfo fields (2-col grid pairs) plus a `.cecheck`-style `saveAddress` checkbox
  (`event.form.address.save/saveHint`). All form-bound elements stay in the DOM (`[class.hidden]`, never `@if`) to avoid
  Angular's `FormControlName`-removal-on-destroy. For edit/copy, `addressMode` defaults to `'new'` and `saveAddress` to
  `false` (don't silently add the event's existing location to the address book on every save).
- **`event-change-registration.component.ts/.html`** — removed dead `get ticketsEnabled()` getter (referenced
  non-existent `this.form`); `maxGuestAmount` numeric field replaced by `lib-stepper-input` in a `.cecheck`-style row,
  `min` = `max(1, sum of non-waitlisted info()?.registration?.participants[].size)` (`1` when no registration data, e.g.
  create); `lib-chip-select-pane` categories replaced by `lib-category-picker` (`allCategories` now exposes `Category[]`
  directly, `toggleCategory(id)` mutates the `categories` FormControl); `shared` checkbox box restyled to
  `bg-surface-container rounded-xl p-4`.
- **Portal pages** (`event-create`/`event-edit`/`event-copy`) — each now implements/exposes `createAddress`; output
  wrapped in `mat-card appearance="outlined" class="m-0 sm:!m-3 overflow-hidden"` (toolbar stays outside, per Phase 1
  pattern). `event-create` drops the `mat-slide-toggle` stepper/single mode switch, passes
  `submitLabel="event.action.publish"`. `event-edit` passes `submitLabel="event.action.saveChanges"` (new key).
  `event-copy` keeps the default `submitLabel`.
- **i18n** — added `event.action.saveChanges`, `event.form.shortText`, `event.form.hint.shortText`,
  `event.form.address.{saved,new,save,saveHint}` (converting `event.form.address` from a leaf string — only used by the
  now-removed `mat-select` dropdown — into an object), `address.message.{saved,error}` (DE+EN).
- Verified via `npx nx lint ui` / `npx nx lint portal-app` (same pre-existing issues only, none new — confirmed by diffing
  against `b5c179f`) and `npx nx build portal-app --configuration=development` (success, same pre-existing Sass
  deprecation warning only). No `libs/ui` → `libs/portal` import introduced.
- **Not done / blocked**: browser QA of the new sectioned form, saved/new address toggle, category pill-grid and
  capacity stepper — no running stack (Postgres + Keycloak) in this environment.

---

### 13. Events board polish — agenda calendar, harmonious filter, header reorder

Full approved spec: `/home/oli.e/.claude/plans/fetch-this-design-file-linear-clover.md` (Events Board polish).
Follow-up after Phase 2 review of the live board. **Backend untouched.**

- **`event-board-calendar/`** — FullCalendar removed entirely (`@fullcalendar/angular`/`core`/`daygrid` uninstalled
  from `package.json`; only consumer was this component). `event-board-calendar.component.scss` deleted. New
  implementation groups `EventBoardService.entries()` by date (`entry.start.substring(0, 10)`) into a `groups`
  computed signal and renders the design's `.agenda` concept: a date header (day number, weekday/month, `N× Event`
  count badge, divider rule) per day, followed by the existing `<portal-event-row>` (`mat-card`-based) for each
  entry — fulfils both "kalender komplett rauswerfen" and "die card ist selbst gebasteltes statt der material card"
  (the FullCalendar day-grid/event chips were the only non-Material "cards" on the board). Same empty state as
  `event-board-list`. This also completes the `.agenda` calendar rebuild previously deferred to Phase 4.
- **`event-board-filter.component.html/.ts`** — removed the `mat-accordion`/`mat-expansion-panel` "Erweitert" section.
  Its contents (date-range picker + history/own/participating toggle buttons) now render directly as a labeled group
  (same `flex flex-col gap-2` + label pattern as the "when"/"category" groups, using the existing
  `event.filter.advanced` key as the group heading), right before the reset button — one flat, harmonious filter
  panel. Removed the now-unused `MatExpansionModule` import.
- **`event-board.component.html`** — desktop header reordered into 3 flex zones: left (`flex-1`) = search +
  result-count, center = "Veranstaltung erstellen" button, right (`flex-1 justify-end`) = mobile filter icon button +
  the cards/rows/calendar/map `mat-button-toggle-group`. Same elements as before, just regrouped — degrades cleanly on
  mobile too.
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only, none new) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only).
- **Not done / blocked**: browser QA of the new agenda view, flattened filter panel, and reordered header — no running
  stack in this environment.

---

### 14. Events board polish round 2 — flat filter, "empty" registration pill, attendee buttons

Follow-up after the user reviewed the live board (dev server + full stack running). **Backend untouched.**

- **`event-board-filter.component.html`** — removed the "Erweitert" grouping entirely (point: "warum erweitert ..
  es gibt einfach Filter und gut"). The "when" preset pills (any/today/weekend/next week) and the date-range picker
  — previously split between the top of the card and the now-removed "Erweitert" section — are now ONE group under
  the existing `event.filter.whenLabel` ("Zeitraum"/"Period") heading, which already fit both concepts. The
  history/own/participating toggle buttons now render as a plain unlabeled row (no special "advanced" tier) right
  before the reset button — one flat, harmonious filter list. Removed the now-unused `event.filter.advanced` key
  from `de.json`/`en.json`.
- **`event-card`/`event-row`** — added `hasRegistration = computed(() => entry().maxGuestAmount > 0)` and wrapped
  `<lib-registration-status>` in `@if (hasRegistration())`. Root cause of "die card ist kompletter Blödsinn": the
  backend defaults `maxGuestAmount`/`remainingSpace` to `0` for events with no `Registration` configured
  (`EventSearchEntryData.kt:61-65`), so every such event showed a misleading "0/0 · 0 Plätze frei" status pill —
  i.e. nearly every card on the board looked identical/broken regardless of the actual event. Now cards for
  events without a registration/capacity system simply omit the status pill.
- **`event-details.component.ts`** — `userParticipant` email match against the Keycloak principal is now
  case-insensitive. `registration-details`/`event-bookbar` already implement the "Teilnahme ändern"/"Absagen"
  buttons for attendees (gated on `userParticipant()`); an exact-case email mismatch was the most likely reason a
  registered attendee never matched and only ever saw the "Teilnehmen" button.
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only).
- **Not done / blocked**: live browser confirmation — headless Firefox crashes in this sandbox (XPIProvider abort,
  no working profile found), no chromium/playwright installed, and a portal-app session needs a Keycloak login this
  session has no credentials for. The registration-status fix and the email-match fix are both best-effort
  diagnoses pending user confirmation against the live app (dev server on :4200, backend on :8080 are running).

---

### 15. Events board polish round 3 — "Vergangenheit anzeigen" joins "Zeitraum", real root cause of "die card ist kompletter Blödsinn"

- **`event-card.component.ts`/`event-row.component.ts`** — **root cause found**: both templates use
  `<mat-card appearance="outlined" ...>`, but `MatCard` was never added to the standalone component's `imports`
  array (unlike `event-board-filter.component.ts`, which imports it correctly). Angular therefore rendered
  `<mat-card>` as an unrecognized element — none of Angular Material's `mat-mdc-card`/`mat-mdc-card-outlined` host
  classes were applied, so the card got no `border-radius`, no border/background/elevation in its resting state.
  Only the hand-written `.ecard:hover`/`.erow:hover` rules (`border-color` + `box-shadow`) ever made the card
  visible — exactly "die ecken sind nicht rund und die card ist nur als hover sichtbar". Fixed by importing
  `MatCard` in both components; the existing `.mat-mdc-card-outlined` styles (already bundled, since the filter
  panel uses `MatCard` on the same page) now apply normally. The previous round's `hasRegistration` fix was correct
  but addressed a separate, secondary issue.
- **`event-board-filter.component.html`** — "Vergangenheit anzeigen" moved from the unlabeled own/participating row
  into the "Zeitraum" pill row, alongside the when-presets (any/today/weekend/next week), as its own toggle pill
  (`service.toggleShowHistory()`).
- **`event-board.service.ts`** — `handlePreselectionChanged`: selecting "Jederzeit" (`value === 'any'`) now also
  calls `includeHistory.set(false)`, turning "Vergangenheit anzeigen" off.
- **`event-board-filter.component.ts`** — `isWhenActive('any')` now additionally requires `!service.showHistory()`,
  so the "Jederzeit" pill is shown as inactive while "Vergangenheit anzeigen" is active. Together with the service
  change, "Jederzeit" and "Vergangenheit anzeigen" are mutually exclusive in both directions, as requested ("wenn
  vergangenheit anzeigen, dann nicht 'jederzeit'").
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only);
  confirmed `.mat-mdc-card-outlined` rules are present in the bundled output (`chunk-Z5SOKIBA.js`).
- **Not done / blocked**: live browser confirmation — same sandbox limitation as round 2 (no working headless
  browser, no Keycloak credentials).

---

### 16. Events board polish round 4 — icon sizing on cards, organizer-as-participant buttons

- **`event-card.component.html`/`event-row.component.html`** — replaced the `!w-X !h-X !text-Y` icon-size overrides
  with `<mat-icon inline>`, following the established pattern from `search.component.html` (icon scales via
  inherited `font-size` instead of fixed pixel width/height). The media icon's size now comes from `text-5xl` on
  the surrounding `.ecard__media` container; the date/place icons inherit the row's `text-sm`/`text-xs`.
- **`registration-details.component.html`** — root cause for "Teilnahme ändern/Absagen-Button fehlt immer noch":
  the template used `@if (canEdit()) {...} @else {...}`, so an organizer who is *also* registered as a participant
  in their own event only ever saw the organizer view (badge, capacity, edit-event/export) — the
  `userParticipant()`-gated "Angemeldet" badge + "Teilnahme ändern"/"Absagen" buttons were in the `@else` branch and
  never rendered for them. Restructured so the organizer block and the participant block are independent
  conditions — an organizer who is also a participant now sees both. Also converted its two `!w-...!h-...!text-...`
  icons (`shield`, `check`) to `<mat-icon inline>`.
- **`event-bookbar.component.ts`/`.html`** (mobile bottom bar) — added a missing `edit` output and "Teilnahme
  ändern" button next to "Absagen" for registered participants, mirroring the desktop sidebar. Wired
  `(edit)="editSelf()"` in `event-details.component.html`.
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only).
- **Not done / blocked**: live browser confirmation — same sandbox limitation as previous rounds.

---

### 17. Events board polish round 5 — self-review: remaining icon-size overrides, mat-card import audit

Self-driven review pass (no new user feedback) across `event-board*`/`event-details*`/`registration/*`, continuing
rounds 3-4's `<mat-icon inline>` and `MatCard` import fixes consistently.

- **`mat-card` import audit** — checked every component rendering `<mat-card>` in the event/registration areas
  (`event-details`, `event-copy`, `event-edit`, `event-board-filter`, `event-board-map`, `event-card`, `event-row`,
  `registration-moderation`); all already import `MatCard` correctly (the two missing cases were fixed in round 3).
  No forbidden `mat-card-header`/`-content`/`-actions`/`-title`/`-subtitle`/`-footer` sub-parts found anywhere.
- **Remaining `!w-X !h-X !text-Y` icon overrides converted to `<mat-icon inline>`** (ancestor already carries the
  matching `text-*` size, same pattern as rounds 3-4):
  - `event-board-list.component.html` / `event-board-calendar.component.html` — empty-state `search_off` icon;
    added `text-5xl` to the wrapping `flex flex-col` container (sibling spans keep their own `text-lg`/`text-sm`).
  - `event-board.component.html` — the 3 active-filter-chip `close` icons (when/category/availability), each inside
    a `text-xs` button.
  - `event-board-map-popup.component.html` — `schedule`/`person`/`pin_drop` meta-row icons, inside a `text-xs`
    ancestor.
  - `event-details-banner.component.html` — hero-placeholder category icon; added `text-6xl` to the `.hero-placeholder`
    flex container.
  - `event-guest-list.component.html` — the "nur für Veranstalter sichtbar" `shield` badge (identical pattern to the
    one already fixed in `registration-details` round 4) and the `mail`/`phone` contact-link icons.
  - `event-participants-stack.component.html` — the "Angemeldet" `check` badge (same pattern as
    `registration-details`/`event-participants-stack`'s sibling badge fixed in round 4).
- **Deliberately left untouched**: `registration-participate-sheet.component.html`'s success-circle `check` icon
  (`!text-4xl !w-9 !h-9` inside a `w-16 h-16` circle, `grid place-items-center`) — a fixed-icon-inside-larger-circle
  pattern that doesn't map cleanly onto `inline`'s inherit-from-ancestor model without risking a size regression;
  and `registration-moderation.component.html` (admin-only registration table) — already flagged out of scope in
  task 10, uses a different inline-CSS-variable styling approach that needs its own pass, not just icon sizing.
  Also confirmed no hardcoded hex colors remain anywhere in `event/`/`registration/`.
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only).
- **Not done / blocked**: live browser confirmation — same sandbox limitation as previous rounds.

---

### 18. Events board polish round 6 — self-review: legacy Material button syntax

Continuation of round 5's self-review, this time covering the third item ("Buttons") of the original review request.
Pure syntax migration to Angular Material 21's directive form (`matButton="filled"/"outlined"`, `matIconButton`) —
same visual styling, no behavior change, `MatButton`/`MatIconButton` were already imported everywhere.

- **`event-board.component.html`** — mobile filter-icon button: `mat-icon-button` → `matIconButton`.
- **`event-delete-dialog.component.html`** — both confirm-dialog buttons: `mat-button mat-stroked-button` →
  `matButton="outlined"`.
- **`registration-cancel-dialog.component.html`**, **`registration-edit-dialog.component.html`**,
  **`registration-participate-manual-dialog.component.html`** — submit/cancel buttons: `mat-flat-button` →
  `matButton="filled"`.
- These 4 dialogs are the only remaining `MatDialog`-based components in the event/registration area (kept as-is per
  task 9); only their button directive syntax was touched, not their structure/styling.
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only).
- **Not done / blocked**: live browser confirmation — same sandbox limitation as previous rounds.

---

### 19. Events board polish round 7 — event-details page card appearance consistency

- **`event-details.component.html`** — top-level page-wrapper `<mat-card>` now has `appearance="outlined"`, matching
  the `event-edit`/`event-copy` page-wrapper cards (`mat-card appearance="outlined" class="m-0 sm:!m-3
  overflow-hidden"`, the "Phase 1 pattern" referenced in task 12). Previously the only full-page wrapper card without
  `appearance="outlined"` (default elevated/shadow style instead of flat/bordered) — now all three full-page wrapper
  cards (`event-details`, `event-edit`, `event-copy`) render consistently.
- Verified via `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation
  warning only).
- **Not done / blocked**: live browser confirmation — same sandbox limitation as previous rounds.

---

### 20. Phase 3 — Addresses + Profile restyle

- **`address.component.{html,ts,scss}`** — replaced the `<mat-table>` + colored-header-bar layout with the "Phase 1
  pattern" page-wrapper (`<mat-card appearance="outlined" class="m-0 sm:!m-3 overflow-hidden">`), a title/subtitle
  header (`address.title`/`address.subtitle`) with Import/Add buttons, an `event-board-list`-style empty state
  (`address.empty.title`/`.subtitle`), and a responsive `grid-cols-1 sm:grid-cols-2 lg:grid-cols-3` card grid — each
  `Address` rendered as an outlined card with a location icon badge, street/streetNumber/zip/city/additionalInfo, and
  a `border-t border-outline-variant` edit/delete `matIconButton` action row. `<mat-paginator>` kept below the grid.
  Removed unused `MatTableModule`/`MatDivider`/`displayedColumns` and emptied the dead `mat-card.address` SCSS rule.
  No "default address" feature — the `Address` model has no such field; flagged as possible future backend work.
- **`address-change-dialog.component.html`** / **`address-delete-dialog.component.html`** — `mat-flat-button` /
  `mat-button mat-stroked-button` → `matButton="filled"`/`matButton="outlined"`, same pairing as the round-6
  `event-delete-dialog` transform.
- **`libs/ui/src/lib/address/address-change/address-change.component.html`** — replaced
  `flex flex-row gap-3` + inline `style="flex: 0 1 100px"`/`style="flex: 0 1 200px"` with Tailwind grids
  (`grid grid-cols-[1fr_6rem] gap-3` for street/streetNumber, `grid grid-cols-[6.5rem_1fr] gap-3` for zip/city),
  removed the invalid Bootstrap class `align-items-stretch` and collapsed the nested wrapper divs. No field/logic
  changes.
- **`account-profile.component.html`** — `<mat-card>` → `<mat-card appearance="outlined" class="h-full">`; replaced
  the colored icon header bar with a plain title/subtitle header (`profile.title`/`profile.subtitle`, new
  `profile.subtitle` key) and a `border-t border-outline-variant p-4` avatar hero (`<lib-avatar [name]="firstName +
  ' ' + lastName" size="lg">` + name/email, mirroring `event-host-block.component.html`), added `AvatarComponent`
  import. Edit mode now uses `<mat-label>` inside `<mat-form-field appearance="outline" class="dense-1"
  subscriptSizing="dynamic">` for the remaining 8 fields + language select, in a `grid grid-cols-1 sm:grid-cols-2
  gap-3`; view mode renders the remaining 6 properties + language in a `grid grid-cols-1 sm:grid-cols-2 gap-x-6
  gap-y-2`. Dropped the redundant hardcoded email/firstName/lastName rows (now covered by the hero). No `.ts` logic
  changes.
- **`account-preferences.component.html`** — `<mat-card class="h-full">` → `<mat-card appearance="outlined"
  class="h-full">`; replaced the colored icon header bar + `<mat-divider>` with a plain `profile.title`-style header
  and a `border-t border-outline-variant p-4` content section; removed the now-unused `MatDivider` import.
- **Dead-code cleanup** — deleted `apps/portal-app/src/core/account/account-address/` (broken import to a
  non-existent `AddressBoardComponent`, zero references) and `apps/portal-app/src/core/address/address-change/`
  (unreferenced placeholder stub `<p>address-change works!</p>` — the real form is `libs/ui/src/lib/address/address-
  change/`, only tidied per above). `account-activity/` remains orphaned but out of scope.
- **i18n** — added `address.subtitle`, restructured `address.empty` into `address.empty.title`/`.subtitle`, and added
  `profile.subtitle` in both `de.json`/`en.json`.
- **Bugfix (reported during this phase)** — `event-row.component.html` (used by both the board's "rows" layout and
  the agenda calendar view) had `<mat-card appearance="outlined" class="erow flex items-center gap-3 p-3">`. Angular
  Material's `.mat-mdc-card` ships an unlayered `flex-direction: column` rule that overrides Tailwind's layered
  `flex`/`items-center` utilities, collapsing the row onto a column on desktop. Fixed by adding `!flex-row`
  (`class="erow flex !flex-row items-center gap-3 p-3"`) — the `!important` flag is required for a Tailwind utility
  to win against Angular Material's unlayered component styles.
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only).
- **Not done / blocked**: live browser confirmation — same sandbox limitation as previous rounds.

---

### 21. Phase 4 — Notifications restyle

"Notifications" = `apps/portal-app/src/core/activity/` (route `/activity`, i18n key `activity.title`) — the `/activity`
page and the toolbar notification-bell dropdown.

- **NEW `libs/ui/src/lib/activity/activity-style.ts`** — `getActivityIcon(type)`, a fixed lookup table mapping
  `Activity.type` (`EVENT_CREATED`/`EVENT_CHANGED`/`PARTICIPANT_ACCEPTED`/`PARTICIPANT_DECLINED`/
  `PARTICIPANT_CHANGED`) to a Material icon (`event`/`edit_calendar`/`person_add`/`person_remove`/`manage_accounts`,
  default `notifications`). Mirrors `category/category-style.ts`'s `getCategoryStyle`. Exported from
  `libs/ui/src/index.ts`.
- **NEW `apps/portal-app/src/core/activity/activity-row/`** — `portal-activity-row`, renders one `ActivityInfo` as a
  row: 40px icon badge (`bg-primary-container`/`text-on-primary-container`, icon from `getActivityIcon`), title (bold
  when unread) + type/actor/timestamp meta line, and the existing `portal-activity-read` action on the right. No
  `mat-card`/`routerLink` — rows live inside the page's outlined card, separated by `divide-y`.
- **`activity-table.component.{html,ts,scss}`** — replaced the `<mat-table>` with a `divide-y` list of
  `portal-activity-row`. The former table-header "mark all read" button moved into a `border-t border-outline-variant`
  action bar shown only when `unread() > 0`. Empty state follows the title/subtitle pattern
  (`activity.empty.title`/`.subtitle`, `<mat-icon inline>notifications_none</mat-icon>`). `<mat-paginator>` kept,
  wrapped in `border-t border-outline-variant`. Removed `MatTableModule`/`MatColumnDef`/`Mat*Cell`/`Mat*Row`/
  `NgClass`/`MatDivider`/`displayedColumns`; emptied the dead `.mat-column-read` SCSS rule. No pagination/data logic
  changes.
- **`activity.component.{html,ts}`** — "Phase 1 pattern" page wrapper (`<mat-card appearance="outlined" class="m-0
  sm:!m-3 overflow-hidden">`), plain title/subtitle header (`activity.title`/new `activity.subtitle`), removed the
  colored icon header bar and now-unused `MatIcon` import.
- **`activity-list.component.{html,ts}`** (notification-bell dropdown rows) — icon badge via `getActivityIcon`
  (replacing the fixed `event_note` icon), fixed the dark-mode-unsafe hardcoded `hover:bg-gray-100` →
  `hover:bg-surface-container`, made the bold title conditional on `!a.read` (was always `font-bold`), dropped the
  per-row `<mat-divider>` (now `divide-y` on the wrapper in `activity-menu`), and removed the now-unused
  `TranslatePipe`/`MatDivider` imports.
- **`activity-menu.component.html`** — `mat-flat-button` → `matButton="text"` for "mark all read"; added an
  icon-led empty state (`activity.empty.title`) when `data().length === 0`; wrapped content in `flex flex-col
  min-w-72 max-w-sm` and `divide-y divide-outline-variant` for `portal-activity-list`. No `.ts` changes.
- **`activity-read.component.html`** — both `mat-flat-button` → `matButton="filled"` (active + loading states).
- **`activity-indicator.component.html`/`.ts`** — both `mat-icon-button` → `matIconButton` (on the `<a
  routerLink="/activity">` and the `<button>`); removed the now-redundant `MatIconAnchor` import (`matIconButton`'s
  selector already covers both `a` and `button` — `MatIconAnchor` is just an alias for the same class).
- **i18n** — added `activity.subtitle`; restructured the flat `activity.empty` string into
  `activity.empty.title`/`.subtitle`; removed the now-orphaned `activity.table.*` keys (the table is gone) — in both
  `de.json`/`en.json`. `activity.type.*` and `activity.action.*` reused unchanged.
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only).
- **Not done / blocked**: live browser confirmation — same sandbox limitation as previous rounds.

---

### 22. Phase 4 — Event-board map: venue-grouped sidebar (deferred from task 6)

`apps/portal-app/src/core/event/event-board-map/event-board-map.component.{ts,html}` — added the `.mapview`
venue-grouped sidebar deferred from task 6, no backend changes (all data already present on `EventSearchEntry`).

- **`.ts`** — new local `VenueGroup` interface (`key`, `street`, `streetNumber`, `zip`, `city`, `lat`, `lon`,
  `entries: EventSearchEntry[]`). New `readonly venues = computed(...)` groups `service.entries()` by
  `street streetNumber|zip city` (skipping entries with `!hasLocation` or `lat===0 && lon===0`, same filter as the map
  markers), mirroring the `groups()` pattern in `event-board-calendar.component.ts`. New `flyToVenue(venue)` —
  `this.map?.flyTo([venue.lat, venue.lon], 15)`; new `openEvent(entry)` — reuses
  `EventNavigationService.navigateToEventDetails`. Added `MatIcon`/`DatePipe`/`TranslatePipe` to `imports`. Renamed the
  Leaflet `Map` import to `Map as LeafletMap` (and the `private map` field type) — it was shadowing the global
  `Map<K,V>` used by the new grouping logic.
- **`.html`** — wrapped the existing map `mat-card` and a new `<mat-card appearance="outlined" class="basis-80
  shrink-0 overflow-hidden">` sidebar in `flex flex-col lg:flex-row gap-2` (stacked on mobile, side-by-side from `lg:`
  up). Sidebar only rendered when `venues().length > 0`; header `event.board.venues`, then a `divide-y` list of venue
  groups (`lg:max-h-[750px] lg:overflow-y-auto` to match `.map-container`'s 750px height). Each venue group: a
  clickable header row (`<mat-icon inline>place</mat-icon>` + street/zip-city + event-count pill) calling
  `flyToVenue(venue)`, and below it a `divide-y` list of its events (title + `start | date:'shortDate'`, `pl-10`
  indent) calling `openEvent(entry)` on click.
- **i18n** — new `event.board.venues` key (de: "Veranstaltungsorte", en: "Venues") in both `de.json`/`en.json`.
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only —
  after renaming the shadowed Leaflet `Map` import, which initially caused `TS2571`/`TS2558`/`TS2339`/`TS2550` errors
  on the `Map<string, VenueGroup>` grouping code).
- **Not done / blocked**: live browser confirmation — same sandbox limitation as previous rounds.

---

### 23. Phase 4 — Dark-mode QA pass

Systematic review of `libs/ui`/`libs/shared` for non-token colors and missing MD3 token mappings that break in one or
both themes. Backend untouched, no logic changes — token mappings and class swaps only.

- **`libs/ui/src/lib/theme/base.scss`** — the `@theme inline` block was missing `--color-primary-container` /
  `--color-on-primary-container` and `--color-error` / `--color-on-error` mappings, so `bg-primary-container
  text-on-primary-container` (used for the icon badges in `address.component.html`,
  `activity-row.component.html`, `activity-list.component.html` from phases 3-4) compiled to classes with **no
  generated CSS rules at all** — these badges rendered with no background tint and default text color in both light
  and dark mode. Added both pairs to the `@theme inline` mapping; confirmed via the built `styles.css` that
  `.bg-primary-container` / `.text-on-primary-container` / `.text-error` / `.border-error` now generate
  `var(--mat-sys-*)`-based rules. Also added `@custom-variant dark (&:where(.dark, .dark *));` so Tailwind's `dark:`
  variant tracks the app's `html.dark` toggle (set by `ThemeService`) instead of `prefers-color-scheme` — previously
  there was no `@custom-variant dark` anywhere in the project, so any `dark:`-prefixed class was disconnected from the
  actual theme switch.
- **`libs/ui/src/lib/layout/app-footer/app-footer.component.html`** — removed `text-gray-600 dark:text-gray-400` and
  `hover:text-gray-900 dark:hover:text-gray-200` (non-token colors, previously only reacting to OS
  `prefers-color-scheme`, not the app's theme toggle). The link now inherits `text-on-surface-variant` from the
  `<footer>` and uses `hover:text-on-surface`.
- **`libs/ui/src/lib/board/event-card/event-card.component.html`** — replaced all three `text-gray-500` usages
  (time range, zip/city, tags row) with `text-on-surface-variant`.
- **`libs/shared/src/lib/confirmation-code/confirmation-code.component.html`** — replaced the hardcoded
  blue/red/green/gray palette with MD3 tokens: `border-gray-300 focus:border-blue-500 focus:ring-2
  focus:ring-blue-200 hover:border-gray-400` → `border-outline focus:border-primary focus:ring-2
  focus:ring-primary/30 hover:border-on-surface-variant`; `[class.border-green-500]` (valid digit) →
  `[class.border-secondary]`; `[class.border-red-500]` + `[class.focus:ring-red-200]` (invalid digit) simplified to a
  single `[class.border-error]`; the error-indicator `text-red-500` → `text-error`; progress-dot bindings
  `[class.bg-blue-500]`/`[class.bg-gray-300]` → `[class.bg-primary]`/`[class.bg-surface-container-high]`.
- Verified via `npx nx lint portal-app` (same 3 pre-existing issues only) and
  `npx nx build portal-app --configuration=development` (success, same pre-existing Sass deprecation warning only).
- **Not done / blocked**: live browser confirmation — same sandbox limitation as previous rounds.

---

## Pending

Browser-based QA per the plan's "Verification" checklist (board layouts incl. the new card hover/outline styling and
the new agenda calendar view, the flattened filter panel and reordered header, event-detail page with the flattened
main column, and the Phase 2 create/edit event form) is still recommended before merging.

---

## Phase 3-4 (future sessions, not detailed here)

- **Phase 3** — Addresses page + Profile screen restyle. Done, see task 20.
- **Phase 4** — Notifications restyle done (task 21); `event-board-map` `.mapview` venue-grouped sidebar done (task
  22); dark-mode QA pass done (task 23). Remaining: default-address backend stub (if needed, out of scope per "backend
  untouched").

---

### 24. Mockup-Parity-Audit — `featured`-Flag, `audience`-Badge, Hero-Share

Full audit + approved plan: `/home/oli.e/.claude/plans/encapsulated-booping-cray.md`. Re-derived the complete mockup
topic list fresh from the Claude Design project ("Open House", `app/app.jsx`/`screens.jsx`/`account.jsx`) and mapped
**every** portal-app screen against it. Result: high parity (most areas already done, often beyond what earlier PLAN.md
sections recorded — bottom-nav, `Address.standard`, `navView` saved/regs, audience *filter*, registration note all
already existed). Only 3 genuine gaps remained, all pure UI-surfacing of data the backend already sends.
**Backend untouched** (only frontend interface fields added for already-transmitted data); **Tweaks panel out of scope**.

- **`featured` flag** — surfaced the existing `featured` field on board cards, board rows and the detail hero.
  - `libs/core/.../search/search.api.ts` — added `audiences: string[]` to the `EventSearchEntry` interface and
    `libs/core/.../event/event.api.ts` — added `featured: boolean` to the `Event` interface. Both were already part of
    the backend payload (`EventSearchEntry.kt` / `Event.kt`) but missing from the frontend types, so the build couldn't
    see them. No backend change.
  - `event/event-card/`, `event/event-row/` — added `readonly featured`/`audiences` computeds; templates render a
    "Empfohlen"/"Featured" pill (`bg-primary-container text-on-primary-container`, `star` icon) in the media-float /
    chip row.
  - `event/event-details-banner/` — added `readonly featured` (from `data().event.featured`) + the same pill in the
    hero category-chip float (float now also shows when `featured()` even with no categories).
- **`audience` badge** — board cards/rows render one neutral pill per `entry().audiences` entry
  (`bg-surface`/`bg-surface-container-high` + `text-on-surface-variant`). **Detail-hero audience badge NOT done**:
  `EventInfo`/`Event` (detail API) carries no `audiences` — flagged as future backend work (add field to the `Event`
  API + mapping).
- **Hero share button** (user chose "share/copy link for everyone") — `event-details-banner` gained a `share` output +
  a glass `share` icon button next to the bookmark. `event-details.component.ts` `shareEvent()` uses the Web Share API
  with a `navigator.clipboard` + toast (`event.message.linkCopied`) fallback, sharing the current event-detail URL.
  Independent of the organizer `share-details` panel.
- **i18n** — added `event.board.featured`, `event.message.linkCopied`, global `action.share` (DE+EN).
- Verified via `npx nx build portal-app --configuration=development` (success, only the pre-existing Sass deprecation
  warning) and `npx nx lint portal-app` (same 3 pre-existing baseline issues only — `event-menu-item.ts:5`,
  `dashboard.component.ts:11`, `app.component.ts:35` — none new).
- **Not done / blocked**: live browser confirmation of the new flags/badges/share button.
- **Flagged future backend work**: detail-hero `audience` badge (needs `audiences` on the `Event`/`EventInfo` API).

### 25. Sechs gemeldete Fehler/Features (Test-Feedback nach §24)

Reine Frontend-Arbeit; die **Backend-Seite der Audience-Zuweisung** (`EventChangeRequest.audienceIds`,
`EventCrudService.create/update`) hatte der Nutzer bereits selbst eingebaut.

- **(1) Kapazitäts-Stepper** — `libs/ui/.../stepper-input`: Default-`step` 5 → 1; mittlere Anzeige ist jetzt ein
  editierbares `<input type="number">` (`setValue` clampt gegen `min`). Einziger Verwender = maxGuests.
- **(2) Audience-Auswahl im Create/Edit** — `AudienceReadAPI` durch die Formular-Kette gereicht
  (`event-create`/`event-edit`/`event-copy` portal + admin `event-change-dialog`/`event-create-dialog` →
  `lib-event-change` → `event-change-single` → `event-change-registration`). Registration-Form hat jetzt ein
  `audiences`-Control + Toggle-Picker (lädt via `audienceResource`), Vorbelegung aus `info.audiences`. Request füllt
  den neuen `audienceIds`-Slot. `AudienceReadAPI` ergänzt um `EventChangeRequest.audienceIds` (core) und
  `AudienceService.getAudience(id)` (portal).
- **(3) Adress-Default** — `event-change-location`: Auswahl jetzt id-basiert (`selectedAddressId` + `selectedAddress`
  computed über `addresses().find(id)`), damit die Standard-Adresse nach dem `reload()`-bedingten zweiten Laden
  referenzstabil im Radio markiert bleibt. „Gespeichert"-Tab + Standard sind im Create vorausgewählt.
- **(4) Sidenav-Menüpunkte** — `NavItem` um `queryParams` erweitert; `app-sidenav` bindet `[queryParams]` +
  query-genaues `routerLinkActiveOptions`; `dashboard.service` listet Entdecken/Wunschliste/Meine Teilnahme/Meine
  Angebote (Deeplinks `/event?view=saved|regs|own`). `EventBoardComponent` liest `?view` → `setNavView`; Board-Service
  kennt navView `own` (→ `ownOnly`).
- **(5) Zeitraum-Default** — `setNavView` setzt `includeHistory=false` (Default heute→∞); Board-Header zeigt für
  saved/regs/own einen Toggle „Vergangenheit anzeigen/ausblenden" (`toggleShowHistory`/`showHistory`).
- **(6) Detail-Hero Audience-Badge** — jetzt freigeschaltet: `EventInfo.audiences: Audience[]` (core) ergänzt
  (Backend liefert es schon, `EventInfo.kt:13`); Banner rendert neutrale Audience-Pills im Hero-Float.
- **i18n** — `event.form.audiences`, `event.board.{showHistory,hideHistory}`, `event.board.intro.{ownTitle,ownSubtitle}`,
  `nav.item.{discover,saved,regs,own}` (+ fehlende `nav.group.*` in `de.json` ergänzt) in DE+EN.
- **Verifiziert**: `nx build portal-app` ✅, `nx build admin-app` ✅ (beide nur Sass-Deprecation-Warnung);
  `nx lint portal-app` = die 3 bekannten Baseline-Issues; admin-Lint-Issues liegen ausschließlich in nicht angefassten
  Dateien (kein neues Problem).
- **Offen**: Live-Browser-QA (insb. Adress-Default-Fix #3 visuell bestätigen).

---

### 26. External-App ans Portal angeglichen (Event-Board + Event-Info)

Genehmigter Plan: `/home/oli.e/.claude/plans/so-jetzt-bitte-die-hashed-tarjan.md`. Die öffentliche `external-app`
optisch/inhaltlich ans Portal-Design angeglichen. **Portal-App und Backend unangetastet.** Komponenten wurden
**external-spezifisch** nachgebaut (gespeist aus dem reduzierten `PublicEvent`-DTO), nicht aus dem Portal geteilt —
die Portal-Komponenten liegen nicht in `libs/ui` und hängen an Portal-Services. Wiederverwendet wurden die bereits
geteilten `libs/ui`-Primitive (`lib-category-chip`, `getCategoryStyle`, `lib-avatar`, `lib-registration-status`
mit `[public]`-Setter) sowie `libs/shared` (`ScrollNearEndDirective`, `LoadingBarComponent`).

- **Event-Board** (`apps/external-app/src/core/event/`) — Board nach Portal-Vorbild, aber **mit weniger Infos** und
  **nur Kacheln/Liste/Kalender — keine Map**.
  - NEU `event-card/` (`.ecard`, 1:1 vom Portal-`event-card` inkl. `.scss`, ohne `featured`/`audiences`/`isRegistered`;
    `MatCard` importiert), NEU `event-row/` (`.erow`, `class="erow flex !flex-row …"`), NEU `event-board-calendar/`
    (Agenda: `groups`-Computed gruppiert nach `start.substring(0,10)`, rendert `app-event-row`).
  - `event-board.component.ts` — neues `layout`-Signal (`cards|rows|calendar`) + `setLayout()`, `totalSize`-Computed;
    `toCardData()` + libs/ui-`EventCardComponent`/`EventCardListComponent` entfernt.
  - `event-board.component.html` — Sticky-Header (Suche + Ergebniszähler + 3er-`mat-button-toggle-group` **ohne**
    map-Toggle), `lib-loading-bar`, `@switch (layout())` (Kalender/Liste/Kachel-Grid) in `libScrollNearEnd` mit
    "Mehr laden", Empty-State; Filter weiter über `lib-event-board-date-filter` (Zeitraum + "Nur verfügbare" +
    "Vergangene anzeigen"), Desktop-Sidebar / Mobile-Slide-in (Slide-in-Hintergrund `bg-white` →
    `bg-surface-container-lowest`).
- **Event-Info / Detail** (öffentlicher Teil der Detailanzeige).
  - `event-info.component.ts/.html/.scss` neu: kategorie-getönter Platzhalter-Hero (`getCategoryStyle`, da `PublicEvent`
    kein Bild hat) mit schwebenden Kategorie-Chips, Fact-Row (Datum/Zeit+Dauer/Ort — Ort zeigt `zip city`/`country`,
    da `PublicEvent` keine Straße/Koordinaten hat), Titel + `shortText`-Lead, Kategorie-Chips + `#tag`-Pills,
    „Über"-Block (`longText` via `[innerHTML]` mit `prose`, Dark-Mode-`--tw-prose-*`-Overrides), Veranstalter-Block
    (`lib-avatar` + `owner.name`). Alle Template-Props als `readonly computed`.
  - `event.component.html` — Seitenlayout mit Aside-Buchungskarte (wie Portal): Hauptkarte = `app-event-info`,
    rechte sticky Aside-`mat-card` = `lib-registration-status` + Teilnehmen-Button. `event.component.ts`-Logik
    (resource, Teilnahme-Dialog-Flow, sessionStorage-Status, OG-Tags) unverändert; `RegistrationStatusComponent`/
    `TranslatePipe` zu den Imports ergänzt.
  - `event-action.component` — Template auf reinen Full-Width-Button reduziert (Divider/`p-4`-Wrapper raus,
    `color="accent"`), damit es sauber in die Buchungskarte passt; Output/`participationPossible`-Logik unverändert,
    `MatDivider`-Import entfernt.
- **i18n** — `event.type`, `event.board.{cards,rows,calendar,results,details}`,
  `event.detail.{about,when,minutes,host}` in `apps/external-app/public/i18n/{de,en}.json`.
- **Verifiziert**: `nx build external-app --configuration=development` ✅ (nur die bekannte Sass-`@import`-Deprecation-
  Warnung), `nx lint external-app` ✅ (0 Issues).
- **Offen**: Live-Browser-QA (Board-Layout-Umschaltung inkl. Agenda, Filter/Infinite-Scroll, Detailseite mit
  Hero/Fact-Row/Aside-Buchungskarte, Teilnahme-Flow, Dark-Mode).

---

### 27. Finder („Durchblättern“) + inverse Filter (Tri-State)

Quelle: Claude-Design-Projekt „Open Event“ (`app/finder.jsx`, `app/finder.css`, `app/app.jsx`), Prompt `Prompt-Finder-und-Filter.md`.

- **Backend**: `EventSearchRequest` + `excludedCategories`/`excludedAudiences` (`mustNot terms` im `EventSearchQueryBuilder`).
  Finder-API um `GET /api/portal/finder/{id}/open` (offene Kandidaten) und `POST /api/portal/finder/preview` (Live-Trefferzahl
  im Editor, gleiche Suche wie die Session → Zahl stimmt mit Kartenanzahl überein) ergänzt. Test `openCandidatesAndPreview` in
  `FinderCrudServiceTest` ✅. Zielgruppen sind echte `Audience`-Entities (kein Raten per Text, kein festes Kinder/Erwachsene).
  `GET /{id}/next` samt `FinderNext` und Test `suggestsActiveEventsInRangeAndRotatesPostponed` entfernt (Frontend nutzt `/open`).
- **Tri-State-Filter**: `libs/core/src/lib/search/tri-filter.ts` (`TriFilter`, `triToggle/triRemove/triIncluded/triExcluded/
  triCount/triFromLists`) — gemeinsame Logik für Entdecken, „Meine Angebote“ und Finder. `lib-category-filter` (Liste mit
  Check-/Block-Badge, Durchstreichen) und `lib-audience-filter` (Pills mit „Ohne“) auf `state: TriFilter` umgestellt, Hinweis
  `filter.tri.hint`, `aria-pressed="mixed"` + `aria-label` „Nur …“/„Ohne …“. Neue `portal-active-filter-chips` auf Entdecken
  (Ausschlüsse rot mit `block`, einzeln entfernbar, Zähler zählt in+out).
- **Finder-Frontend** (alte Komponenten `finder-details/-swipe/-entry-list/-editor` ersetzt): Routen `/finder`, `/finder/:id`.
  `finder-board` (Karten-Grid, Kriterien-Chips, Fortschritt, Zähler-Pills, Starten/Weiter/Ergebnisse), `finder-editor-sheet`
  (Dialog ≥760 px / Bottom-Sheet mobil via `FinderEditorLauncher`, Validierung beim Absenden, Live-Trefferzahl),
  `finder-session` (Seitenleiste mit Tabs + Inline-Bestätigung für Zurücksetzen/Löschen, Karten-Stack mit Peek, Bewerten per
  Button/Wischen/Tastatur, Undo-Stack + Undo-Toast, Später-Runde, Fertig-/Keine-Treffer-Zustand), `finder-swipe-card`
  (Pointer-Drag ±12°, Schwelle 110 px, Stempel, Exit-Animation 230 ms), `finder-rated-list` (Segmented zum Umbewerten,
  „Anmelden“ öffnet `RegistrationParticipateSheetComponent`). Bewertungen werden optimistisch lokal gesetzt und im Hintergrund
  gespeichert. Feedback per `HotToastService` (Projektregel statt `MatSnackBar`).
- **i18n**: `finder.*` komplett neu, `filter.tri.*` (DE/EN).
- **Verifiziert**: `nx build portal-app` ✅, ESLint ohne neue Issues, Backend-Test ✅.
- **Offen**: Live-Browser-QA (Wischen Touch/Maus, 375 px, Dark Mode) — Backend muss für die neuen Endpunkte neu gestartet werden.

---

### 28. UI-Redesign Portal + Gateway für Gruppen

Quelle: Claude-Design-Artefakt „Open Event“. Umgesetzt ist nur, wofür es ein Backend gibt.

- **Theme** (`libs/ui/src/lib/theme`): neue neutrale Farbwelt (hell/dunkel), Roboto 700 lokal, Bausteine `.panel`, `.panel-list`, `.page-head`,
  `.page-bar`, `.empty-state`, `.dialog-head/-body/-actions`. Dialoge erscheinen mobil als Bottom-Sheet. Wirkt auch in Admin- und External-App.
- **Layout**: Toolbar, einklappbare Seitenleiste, mobile Tab-Leiste (`lib-app-tabs`).
- **Portal**: Entdecken, Merkliste, Anmeldungen, Angebote, Detailseite, Assistent, Bearbeiten/Kopieren, Teilnehmerverwaltung, Finder, Adressen,
  Benachrichtigungen, Profil, Feedback, Datenschutz und alle Dialoge.
- **Gateway Gruppen**: `gateway/backoffice/{area,property,group}` und `gateway/portal/{area,property,group}`, `GroupGuardServiceTest`.
- **Playwright**: Selektoren in `test/playwright/tests` an das neue Markup angepasst (noch nicht gegen eine echte Umgebung gelaufen).
- **Verifiziert**: Backend-Tests, Build und Lint aller drei Apps, Sichtprüfung im Browser mit nachgestellten API-Antworten (Desktop, mobil, dunkel).
- **Offen**: Rollen `group.read`, `group.admin` in Keycloak anlegen; Test gegen das echte Backend; UI für Gruppen.
- **Mangels Backend ausgelassen**: Tickets/Sitzplan/Einlass, Schwarzes Brett/Freigaben, Lobpreis, Kinder & Jugend, Adress-Bezeichnung,
  Veranstalter-Auswahl beim Anlegen.

---

### 29. Suche für Gruppen und Mitglieder

- **Grundsatz**: Der Index dient nur zum Suchen und darf private Daten enthalten. Was ausgeliefert wird, entscheiden Transfer-Objekte im Gateway.
  Detailansichten lesen immer direkt aus der DB.
- **Index** `core/search/group` und `core/search/member`: Termine und Eigenschaften sind `nested`, damit Wochentag und Tageszeit am selben Termin passen müssen.
  Neu indiziert wird bei Änderungen an Gruppe, Mitgliedern, Terminen, Gebiet sowie (Mitglieder) Account und Profil.
- **Endpunkte**: `POST /api/portal/group/search` (`GroupSearchTransfer`, fremde Entwürfe ausgeblendet, ohne Statusfilter nur aktive),
  `POST /api/backoffice/group/search`, `POST /api/backoffice/member/search` (beide `group.admin`).
- **Fix Events**: `EventSearchEntryData.geoPoint` war `[lat, lon]`, OpenSearch erwartet `[lon, lat]`.
- **Offen**: Nach dem Deployment `group`, `member` und `event` über das Such-Setup im Backoffice neu aufbauen. Umbenannte Kategorien, Zielgruppen und
  Eigenschaften stehen erst nach der nächsten Änderung der Gruppe oder einem Neuaufbau im Index.

---

### 30. Hauskreise im Portal (Frontend)

- **Seiten** `apps/portal-app/src/core/group`: Übersicht mit Filtern, Liste und Karte, Details mit Anfragen/Mitmachen, Mitgliederliste, Gründen/Bearbeiten.
  Menüpunkt „Gemeindeleben → Hauskreise“ mit `group.read`, Gründen darf jeder, bearbeiten nur Leitung und Gastgeber.
- **Datenquelle**: Nur die Übersicht nutzt die Suche. Details, Mitglieder und Bearbeiten lesen aus der DB.
- **Eigenschaften** sind generisch: Zahl 1 bis höchstens 10 wird als Skala gezeigt, Ja/Nein als Chip und Filter, alles andere als „Name: Wert“.
- **Speichern**: erst Gruppe, dann Termine und Chats einzeln. Nach einem Teilfehler legt ein erneutes Speichern nichts doppelt an.
- **Verifiziert**: Build und Lint Portal, Sichtprüfung im Browser mit nachgestellten API-Antworten (Desktop, mobil, dunkel), Backend-Suite 288 Tests.
- **Offen**: Rollen in Keycloak; Test gegen das echte Backend. Gebiete, Eigenschaften und Treffpunkte siehe 31.
- **Mangels Backend ausgelassen**: Neuigkeiten, Links & Material, eigene Veranstaltungen, E-Mail an alle, Export, Geburtstage, weitere Verantwortliche ernennen.

---

### 31. Verwaltung für Gebiete und Eigenschaften, Treffpunkte

- **Admin-App** `core/area` und `core/property`: Menü „Gemeindeleben“ mit `group.admin`. Liste und Formular nebeneinander, Gebiete per Klick in die Karte.
  Genutzte Gebiete lehnt das Backend beim Löschen ab; eine gelöschte Eigenschaft verschwindet bei allen Gruppen.
- **Treffpunkt**: Jedes aktive Mitglied kann eine eigene Adresse anbieten (`PUT|DELETE /api/portal/group/{id}/member/address`).
  Ausgeliefert wird sie als `GroupMeetingPlace` in `GET /{id}/member`, also nur an aktive Mitglieder und direkt aus der DB.
- **Karte** der Gebiete liegt als `lib-area-map` in `libs/ui`, genutzt von Portal und Admin-App.
- **Entschieden**: Bei wem ein einzelner Termin stattfindet, klärt die Gruppe im Gruppenchat, das wird bewusst nicht verwaltet.
- **Offen**: Test gegen das echte Backend.

---

### 32. Neuigkeiten und Veranstaltungen im Hauskreis

- **Neuigkeiten** nutzen die `Announcement` der Events über die Relation `group_announcement` (`V3__group-schema.sql`).
  Lesen dürfen aktive Mitglieder, schreiben und löschen nur die Leitung (`canWriteAnnouncements`). Beim Löschen einer Gruppe verschwinden ihre Neuigkeiten.
- **Benachrichtigung** bei neuer Neuigkeit wie bei den Events: Aktivität `group.announcement.added` in der App und Mail (Vorlage für den Typ im Backoffice anlegen).
- **Veranstaltungen der Mitglieder**: `GET /api/portal/group/{id}/event` liefert kommende, veröffentlichte, aktive Events, die ein aktives Mitglied anbietet.
  Direkt aus der DB, nur für aktive Mitglieder. `group` hängt von `event` ab, nicht umgekehrt.

---

### 33. Rechte und freie Plätze im Hauskreis

- **Rechte**: `group.write` gibt es nicht mehr. Im Portal reicht `group.read`; wer gründet, wird Leitung, und ändern dürfen nur Leitung und Gastgeber der Gruppe
  (wie der Owner bei Events). `group.admin` bleibt für die Admin-App.
- **Freie Plätze** (`V3__group-schema.sql`): Schalter `openForRequests` und optional `maxMembers` (einschließlich Leitung). Daraus berechnet das Backend
  `availability` (`OPEN`, `FULL`, `CLOSED`) und `freeSeats`. Neue Anfragen gehen nur bei `OPEN`; offene Anfragen darf die Leitung auch bei `FULL` annehmen.
- **Suche**: Filter `openOnly`. Der Index `group` muss dafür neu aufgebaut werden.

---

### 34. Benachrichtigung bei Anfragen im Hauskreis

- **App und Mail**: `group.member.requested` an Leitung und Gastgeber, `group.member.confirmed` und `group.member.rejected` an die anfragende Person.
  Geänderte oder zurückgezogene Anfragen, Verlassen und das Löschen der Gruppe lösen nichts aus.
- **Vorlagen** für die drei Mail-Typen im Backoffice anlegen. Verfügbar sind `group`, `name` und `note`.
- **Flyway**: Alles zu den Gruppen steht in `V3__group-schema.sql`. Wo V3 schon gelaufen ist, passt die Prüfsumme nicht mehr.

---

### 35. Rollen und Zuständigkeiten im Hauskreis

- **Rollen**: Die Leitung macht aktive Mitglieder im Portal zu Leitung, Gastgeber oder Mitglied (`PUT /api/portal/group/{id}/member/{memberId}/role`). Eine Leitung muss bleiben.
- **Zuständigkeiten** (`core/responsibility`, Tabellen in `V3__group-schema.sql`): Stammdaten in der Admin-App mit `group.admin`, vergeben von Leitung und Gastgebern
  (`PUT /api/portal/group/{id}/member/{memberId}/responsibility`). Sie bringen keine Rechte mit; sehen können sie aktive Mitglieder.
- **Rechte** liefert das Backend als Boolean: `canEdit`, `canDelete`, `canJoin`, `canLeave` in `GroupInfo`, `canChangeRole` und `canChangeResponsibilities` je Mitglied.
- **E-Mail an alle**: Nur für die Leitung (`canMailMembers`). `GET /api/portal/group/{id}/member/mail` liefert einen fertigen `mailto:`-Link per BCC an alle aktiven
  Mitglieder, die ihre Adresse freigegeben haben. Alternative für alle: eine Neuigkeit.
- **Links & Material** (`core/reference`, Gruppe über `GroupReferenceRelation`, Tabellen in `V3__group-schema.sql`): `GET|POST /api/portal/group/{id}/reference`,
  `PUT|DELETE /{id}/reference/{referenceId}`. Links haben Überschrift (`section`) und Beschreibung, `PUT /{id}/reference` mit den ids setzt die Reihenfolge (`group_reference.position`).
  Nur https-Links, keine Dateien. Lesen aktive Mitglieder, pflegen nur die Leitung (`canChangeReferences`).
- **Mitgliederliste**: „Dabei seit“ ist das Anlagedatum der Mitgliedschaft (Tag der Anfrage). Den Geburtstag sehen Mitglieder nur mit `shareBirthday`;
  das Backend liefert ihn ohne echtes Jahr (immer 2000). Export ist bewusst nicht vorgesehen.
- **Chat-Dienste**: zusätzlich `THREEMA` und `OTHER` (beide nur https). Besucher sehen über `hasChannels` nur, dass es einen Chat gibt, nicht den Link.
- **Erklärtexte**: `Property.description` (höchstens 500 Zeichen), gepflegt in der Admin-App, angezeigt an den Skalen im Hauskreis und beim Bearbeiten.
- **Teilen-Knopf**: kopiert die Adresse der Detailseite, nur bei aktiven Hauskreisen. Es gibt keinen öffentlichen Freigabe-Link wie bei Events.

## 36. E2E-Tests gegen einen lokalen Stack
- `test/run-local.sh` startet Postgres 18, OpenSearch 3.10.1, Keycloak, Mailpit, Backend und Frontends per podman-compose und lässt Playwright dagegen laufen (Details in `test/README.md`).
- Hauskreise sind im Login-Setup als kompletter Ablauf enthalten, dazu 8 Portal-Ansichten und 3 Backoffice-Seiten.
- Dabei behobene Funde: fehlende Beschriftungen an Symbol-Knöpfen, `lib-popover` (`libs/ui`) statt `mat-menu` für Kategorie, Zielgruppe und Benachrichtigungen, Adressformular wird vor dem ersten Rendern befüllt.

---

## 37. Core in Schichten, schaltbare Module, Menü aus dem Backend
- **Ziel**: `core/platform`, `core/base` und `core/module` (event, group, venue); Module im Backoffice schaltbar; das Backend liefert das Menü nach Rechten und aktiven Modulen.
- **Schritt 1 erledigt** (Entkoppeln): Gebiete, Eigenschaften und Zuständigkeiten verwaltet `GroupCrudService` (`/api/backoffice/group/area`, `/property` und `/responsibility`, lesend ebenso unter `/api/portal/group`), ihre eigenen Services kennen keine Nutzer mehr; `LocationImportService`, `PublicAccount` im Core, `SearchService` nur noch für Info und Setup,
  `GeoLocationResolver` ohne Fachobjekte. Unbenutzte `api/*API.kt` und `core/message` gelöscht.
- **Schritt 2 erledigt** (Verschieben): alle Pakete liegen in `core/platform`, `core/base` und `core/module`; `LayerTest` (ArchUnit) prüft die Abhängigkeiten.
- **Schritt 3 erledigt** (Modulstatus): `BusinessModule` je Modul (`EventModule`, `GroupModule`), Status über `ModuleService` in der Tabelle `setting` (`module.<key>.enabled`, fehlt = aktiv), `GET /api/backoffice/module` und `PUT /api/backoffice/module/{key}/enabled` (`settings.admin`).
  `@RequiresModule` an Portal- und External-Controllern, ausgewertet im `ModuleFilter` (Modul aus: 404); `RequiresModuleTest` verlangt die Annotation. Mails, Telegram, neue Aktivitäten und Feed-Einträge des Moduls entfallen, Aufräum-Jobs, Suchindex und Backoffice laufen weiter.
- **Schritt 4 erledigt** (Menü): Einträge stehen im Code (`BusinessModule.menuItems`, übrige in `MenuDefinitionService`), Anordnung in `menu_group` und `menu_item`; `MenuSetup` legt fehlende Einträge beim Start an. `GET /api/portal/menu` und `GET /api/backoffice/menu` liefern das Menü nach Rechten,
  Modulen und Sichtbarkeit (ausgeschaltete Module: im Portal weg, im Backoffice `active: false`), `GET/PUT/DELETE /api/backoffice/menu/{app}/layout` (`settings.admin`) pflegt es.
- **Schritt 5 erledigt** (Portal und Admin-App): beide laden das Menü vom Backend (`MenuService` in `libs/portal` und `libs/admin`, `DashboardService`), Startseite ist der erste erreichbare Eintrag, bei einem Ladefehler erscheint ein Hinweis mit „Erneut versuchen“.
  `canActivateModule` sperrt im Portal die Routen ausgeschalteter Module; der Adress-Import und die Veranstaltungen im Hauskreis entfallen ohne Modul `event`.
- **Schritt 6 erledigt** (Seite „Module & Menü“, `apps/admin-app/src/core/module`): Module schalten mit Rückfrage, Menü von Portal und Backoffice per Ziehen oder Pfeiltasten anordnen, Einträge ausblenden, untere Leiste auf dem Handy, Standard wiederherstellen.
- **Entschieden**: Ein ausgeschaltetes Modul bleibt im Backoffice erreichbar („inaktiv“). Die Menü-Tabellen kommen in `V1__initial-schema.sql`;
  wo V1 schon gelaufen ist, müssen sie von Hand angelegt und die Prüfsumme repariert werden.

---

## 38. Sites und Berechtigungen je Site
- **Ziel**: Sites (Standorte) mit Räumen, Venues und Gruppen, Schritt für Schritt vom Datenmodell aus. Tabellen in `V4__site-schema.sql`.
- **Erledigt** (Site): `core/module/site` mit Status, Bild und Adresse (gehört dem System-Account).
- **Erledigt** (Berechtigungen): `PermissionSet` in `core/base/permission` ist allgemein, `SitePermissionSetRelation` bindet ein Set an eine Site, die Rollen gibt `SiteRole` vor (`group.read`, `group.manage`, keine schließt die andere ein). Geprüft wird über `SiteCrudService.hasRole`, nicht über Keycloak.
- **Entschieden**: Die Zuordnung hängt immer an der Person. Hängt ein Set an einer Gruppe, pflegt `GroupPermissionService` die Zuordnung der aktiven Mitglieder mit; ein Austritt entzieht das Set auch dann, wenn es vorher persönlich vergeben war.
- **Erledigt** (Backoffice): `/api/backoffice/site` (`site.admin`) und die Seite „Sites“ in der Admin-App. Ungültige Eingaben (`InvalidRequestException`) beantwortet das ganze Backend mit 400.
- **Erledigt** (Räume): `core/module/site/room` mit Name, Bezeichnung (`label`, meist die Raumnummer), Etage als Zahl (0 = EG), Kapazität, Art und Status. Reihenfolge nach Etage, dann Name. Verwaltung unter `/api/backoffice/site/{id}/room` und auf der Seite „Sites“.
- **Entschieden**: Jeder physische Raum ist ein `room`, auch der Gottesdienstraum, damit er reservierbar ist. Ein Venue verweist auf einen Raum und ergänzt Bestuhlung und Tickets.
- **Erledigt** (Buchungsrechte): `room_access` legt fest, welche Gruppen einen Raum buchen dürfen. Buchen darf eine Person mit der Rolle `room.book` an der Site, und zwar für ihre eigenen Gruppen, die am Raum eingetragen sind (`RoomAccessService.getBookableGroups`). Zugeordnet werden die Gruppen im Raumformular (`/api/backoffice/site/{id}/room/{roomId}/group`). Ob eine Buchung bestätigt werden muss, steht am Raum (`confirmation_required`), bestätigen soll `room.manage`.
- **Erledigt** (Einzelbuchung): `core/module/group/booking` mit den Status `REQUESTED`, `CONFIRMED`, `REJECTED` und `CANCELED`. Nur eine bestätigte Buchung belegt den Raum, es gilt „wer zuerst kommt“; beim Buchen und Bestätigen wird dafür die Zeile des Raums gesperrt. Stornieren darf, wer gebucht hat oder `room.manage` hat. Verlässt die Person die Gruppe, bleibt die Buchung.
- **Erledigt** (Serienbuchung): `core/module/group/booking/series` nutzt `schedule` für den Rhythmus und legt jeden Termin bis `valid_until` (höchstens ein Jahr) als eigene Buchung an. Belegte Termine zeigt die Vorschau, gebucht werden nur die freien. Bestätigt oder abgelehnt wird die Serie als Ganzes, einzelne Termine lassen sich stornieren. Gemeinsame Regeln und Sperre liegen in `RoomBookingRuleService`.
- **Erledigt** (Ablehnungsgrund): Beim Ablehnen ist ein Grund Pflicht (`reason` an der Buchung, höchstens 255 Zeichen). Ist er bei einer abgelehnten Buchung leer, war der Termin beim Bestätigen der Serie schon belegt.
- **Erledigt** (Portal-Endpunkte): `/api/portal/room` mit Räumen, Belegung, eigenen Buchungen, Buchen, Vorschau, Serie und Storno. Zugriff geben nur die Rollen an der Site (`RoomAccessService.getAccess`), keine Keycloak-Rolle. Die Belegung mit Titel und Gruppe sehen alle, die den Raum buchen oder verwalten dürfen. Gesperrt, sobald das Modul `group` oder `site` aus ist.
- **Erledigt** (Menü): „Räume“ (`/room`) erscheint bei `room.book` oder `room.manage` an einer aktiven Site. Solche Rechte liefert ein `MenuPermissionProvider` zusätzlich zu den Keycloak-Rollen.
- **Erledigt** (Portal-Seiten): `/room` zeigt die Räume je Site, `/room/details/:id` die Belegung je Woche, das Buchungsformular (einzeln oder als Serie, mit Vorschau) und das Stornieren. Stil wie bei den Hauskreisen, im Claude Design gibt es für Räume keine eigene Seite.
- **Erledigt** (Freigaben): `/room/requests` zeigt je Anfrage eine Karte (eine Serie ist eine Karte), freigeben oder mit Grund ablehnen. Erreichbar über den Knopf auf `/room`, nur mit `room.manage`. Endpunkte: `GET /api/portal/room/request`, `PUT …/booking/{id}/confirm|reject` und `PUT …/series/{id}/confirm|reject`.
- **Erledigt** (Meine Buchungen): `/room/own` zeigt die eigenen kommenden Buchungen und Anfragen samt Ablehnungsgrund, eine Serie als eine Karte. Stornieren wie in der Belegung (`RoomBookingRowComponent`).
- **Erledigt** (Benachrichtigungen): App und Mail. `room.booking.requested` geht an alle mit `room.manage` an der Site, `room.booking.confirmed` und `room.booking.rejected` an die buchende Person. Eine Serie löst nur eine Benachrichtigung aus, sofort bestätigte Buchungen keine. `room.booking.canceled` geht an die buchende Person, wenn jemand anderes storniert, der Hinweis führt zum Raum. Der Hinweis in der App führt zu den Freigaben bzw. zu „Meine Buchungen“. Dabei behoben: Ein Klick auf einen Hinweis in der Glocke öffnet jetzt für alle Bereiche die passende Seite, vorher wurde er nur als gelesen markiert.
- **Erledigt** (Freigabe per Link): Die Mail zur Anfrage enthält je Person mit `room.manage` einen eigenen Link in die External-App (`/external/room/{token}`, Tabelle `room_booking_approval`). Dort lässt sich ohne Anmeldung freigeben oder mit Grund ablehnen, entschieden wird erst per Knopf. Das Recht wird bei jedem Aufruf geprüft. Diese Mail geht ohne Kopie an die Admin-Adresse raus (`NotificationService.processPersonal`), weil der Link persönlich ist. Endpunkte: `GET /api/external/room/{token}`, `PUT …/confirm|reject`.
- **Erledigt** (Ablauf): Anfragen ohne Entscheidung laufen nach 3 Tagen ab, einzelne spätestens zu ihrem Beginn (Status `EXPIRED`, `RoomBookingExpireService`, alle 15 Minuten). Die buchende Person bekommt `room.booking.expired` in der App und per Mail.
- **Vorlagen** für die fünf Mail-Typen im Backoffice anlegen, Entwürfe liegen als `templates/room.booking.*.html`. Verfügbar sind `room`, `site`, `group`, `name`, `title`, `reason`, `dates`, `occupiedDates` (Termine einer Serie, die beim Freigeben schon belegt waren), `expires` und bei der Anfrage `link`.
- **Erledigt** (Venues, Schritt 1): `core/module/site/venue` statt `core/module/venue`. Ein Raum hat höchstens ein Venue (`venue.room_id` ist eindeutig), die Adresse kommt von der Site. `venue_access` schränkt auf Gruppen ein (`VenueAccessService`), ohne Eintrag ist das Venue für alle offen. Wird die letzte zugeordnete Gruppe gelöscht, bleibt der Eintrag stehen (`group_id` hat keinen Fremdschlüssel) und das Venue gesperrt, bis eine andere Gruppe zugeordnet oder es im Backoffice für alle geöffnet wird. Verwaltung im Backoffice am Raum: `GET /api/backoffice/site/{id}/venue`, `PUT|DELETE …/room/{roomId}/venue`, `…/venue/group`. Die Rolle `venue.manage` gibt es an der Site, sie hat noch keine Wirkung.
- **Entschieden** (Layouts): Ein Venue hat mehrere Layouts mit Blöcken und Plätzen, höchstens eines ist Standard. Plätze behalten beim Speichern ihre id. Sobald Tickets verkauft sind, ist das Layout gesperrt, Änderungen gehen nur an einer Kopie.
- **Erledigt** (Layouts im Backend): `core/module/site/venue/layout`, Tabellen `venue_layout`, `venue_layout_block` und `venue_layout_seat`. Ein Layout wird immer als Ganzes gespeichert, Reihenfolge der Blöcke wie im Request. Blöcke und Plätze mit id bleiben erhalten (auch beim Wechsel des Blocks), ohne id werden sie neu angelegt, fehlende gelöscht. Endpunkte: `/api/backoffice/site/{id}/room/{roomId}/venue/layout` mit `/{layoutId}`, `…/default` und `…/copy`. Die Sperre nach dem Ticketverkauf fehlt noch, sie kommt mit den Tickets.
- **Erledigt** (Editor, Teil 1): Layouts am Venue anlegen, kopieren, löschen und als Standard festlegen. Die Editor-Seite `/site/{siteId}/room/{roomId}/layout/{id}` erzeugt Blöcke und Reihen per Formular und zeigt eine Vorschau, in der sich die Platzart je Platz setzen lässt. Beim Verlassen mit ungespeicherten Änderungen wird nachgefragt. Die Logik liegt in `site-layout.model.ts`.
- **Erledigt** (Editor, Teil 2): Die Ansicht „Raumplan“ zeigt die Blöcke an ihrer Position. Verschieben per Ziehen (Raster 10) oder Pfeiltasten, Drehen in Grad um die Blockmitte, dahinter ein Bild per Adresse mit Deckkraft, Größe und Position. `pos_x`/`pos_y` ist die linke obere Ecke des ungedrehten Blocks. Blöcke ohne Position ordnet die Ansicht automatisch an, gespeichert wird das erst beim ersten Verschieben oder Drehen.
- **Erledigt** (Events und Venues im Backend): `core/module/eventvenue` verbindet Event, Site und Gruppe, keines der drei kennt es. `event_venue` hält je Event ein Venue und optional ein Layout. Wählbar sind aktive Venues in aktiven Räumen und Sites, die für alle offen sind oder zu einer Gruppe gehören, in der die Person aktiv ist; ein schon gewähltes Venue darf bleiben. Das Event übernimmt die Adresse der Site über den Erweiterungspunkt `EventLocationProvider`, Adressänderungen an der Site gehen an alle noch nicht beendeten Events. Endpunkte: `GET /api/portal/venue` (Auswahl) und `GET|PUT|DELETE /api/portal/event/{id}/venue`.
- **Erledigt** (Auswahl im Portal): Beim Anlegen, Bearbeiten und Kopieren gibt es neben gespeicherter und neuer Adresse „Venue“ mit Layout, das Standard-Layout ist vorausgewählt. Das gemeinsame Formular `lib-event-change-location` zeigt das nur, wenn die App eine `EventVenueReadAPI` mitgibt. `EventVenueService` im Portal speichert Event und Zuordnung nacheinander; klappt nur die Zuordnung nicht, bleibt das Event bestehen und es erscheint ein Hinweis. Die Event-Seite zeigt Venue, Site und Raum über der Adresse.
- **Erledigt** (Raumbelegung im Backend): Ein Venue gibt es nur zusammen mit einer Raumbuchung. Wählbar ist es deshalb nur für Personen, die den Raum für eine ihrer Gruppen buchen dürfen; bei mehreren Gruppen ist `groupId` Pflicht. `event_venue.booking_id` zeigt auf die Buchung, sie folgt den normalen Regeln (Bestätigung, „wer zuerst kommt“). Wird das Event verschoben, wird in einem Schritt storniert und neu gebucht; ist der Raum belegt, bleibt alles beim Alten. Absagen, Löschen und Wechsel des Venues stornieren die Buchung. Das Event-Modul kennt dafür nur den Erweiterungspunkt `EventReservation`. Den Stand der Buchung sieht nur der Besitzer des Events.
- **Erledigt** (Raumbelegung im Portal): Darf die Person den Raum für mehrere Gruppen buchen, ist die Gruppe Pflicht, bei einer wird sie automatisch genommen. Vor dem Speichern prüft `EventVenueService` die Belegung; ist der Raum belegt, wird nichts gespeichert. Den Stand der Buchung samt Ablehnungsgrund sieht der Besitzer auf der Event-Seite (`RoomBookingStatusComponent`, auch in „Meine Buchungen“).
- **Erledigt** (vorhandene Buchung übernehmen): Deckt eine eigene Buchung oder Anfrage für die gewählte Gruppe die Zeit des Events ab, wird sie übernommen (`event_venue.booking_adopted`). Sie bleibt beim Absagen, Löschen, Verschieben oder Venue-Wechsel bestehen. Mehrere Events können sie nutzen, solange sie sich zeitlich nicht überschneiden. Ob der Raum frei ist, prüft `GET /api/portal/venue/{id}/availability`.
- **Erledigt** (Abgleich mit dem Portal-Design): Der Schritt „Adresse“ zeigt eine Liste „Veranstaltungsort“ mit gespeicherten Adressen, Venues und „Neue Adresse eingeben“. Die Bestuhlung zieht mit den Tickets nach „Sonstiges“ um.
- **Erledigt** (erneut anfragen): Ist die Raumbuchung eines Events abgelehnt, abgelaufen oder storniert, kann der Besitzer sie auf der Event-Seite erneut anfragen, bei Räumen ohne Freigabe direkt neu buchen. Bei abgesagten oder begonnenen Events fehlt der Knopf.
- **Erledigt** (Venue in der Admin-App): Beim Anlegen und Bearbeiten eines Events lässt sich ein Venue wählen, die Event-Seite zeigt Venue, Site, Raum und den Stand der Buchung. Es zählen die Rechte des Veranstalters, gebucht wird in dessen Namen. Endpunkte mit `event.admin`: `GET /api/backoffice/venue?accountId`, `GET …/venue/{id}/availability` und `GET|PUT|DELETE /api/backoffice/event/{id}/venue`. Den Ablauf beim Speichern teilen sich Portal und Admin-App im `EventVenueChangeService` (`libs/ui`).
- **Erledigt** (Venue auf der Freigabeseite): Die External-App zeigt in der Ort-Kachel eines geteilten Events den Namen des Venues, Site und Raum über PLZ und Ort. Straße und Raumbuchung bleiben dort weg. `GET /api/external/event/{id}/venue` liefert nur diese Namen und nur für veröffentlichte Events mit aktivem Link; ist das Modul `site` oder `group` aus, bleibt die Seite ohne Venue.
- **Entschieden** (Tickets): Ein Ticket ist keine eigene Anmeldung, sondern gehört zu einem Teilnehmer, eines je Person, kostenlos. Vorreservierungen haben einen freien Namen. Plätze werden 5 Minuten gehalten, für Gäste ohne Konto 30 Minuten. Wer bei Pflichtplatz von der Warteliste nachrückt, bekommt automatisch einen freien Platz.
- **Erledigt** (Lücken bei Räumen): `event_venue.setup_minutes` und `teardown_minutes` verlängern die Raumbuchung (`BookingSlot`), auch beim Verschieben und bei der Prüfung auf freie Zeiten. Beim Verschieben darf der Beginn in der Vergangenheit liegen; muss die Site den Raum bestätigen, lässt sich ein laufendes Event nicht über die bestätigte Zeit hinaus verlängern. `GET …/venue/usage` und `…/venue/layout/{id}/usage` im Backoffice zählen kommende Events vor dem Löschen.
- **Erledigt** (Lücken bei Anmeldungen): `RegistrationLockService` lässt Änderungen an einer Anmeldung nacheinander laufen. Die Sperre gilt nur innerhalb einer Backend-Instanz (`replicas: 1`). Eine Vergrößerung ohne genug freie Plätze wird mit 400 abgelehnt. `PUT /api/external/ticket/{token}/size` ändert die Personenzahl ohne Login, 0 sagt ab. Das geht ohne Tickets oder auf der Warteliste, bei Tickets dort höchstens bis zur bisherigen Zahl.
- **Erledigt** (Ticket-Tabellen): `ticket_settings`, `ticket`, `seat_reservation`, `seat_hold`, `event_place` und `event_venue.seat_selection` in V4. `event_place` hält gebuchte, gehaltene und vorreservierte Plätze, damit die Datenbank Doppelbelegungen verhindert. Die Platz-Tabellen werden noch nicht benutzt.
- **Erledigt** (Tickets im Backend, Teil 1): `core/module/event/ticket`. `TicketService.sync` gleicht die Tickets nach jeder Änderung an der Anmeldung ab: ausgestellt wird nur bei `tickets_enabled` und nur mit festem Platz, nicht auf der Warteliste. Weggefallene Tickets bleiben als `CANCELED` (Gast) oder `REVOKED` (Veranstalter) erhalten. `ticket_settings` schaltet die Warteliste ab und begrenzt die Absage durch den Gast; ohne Eintrag gibt es eine Warteliste und die Absage geht bis zum Beginn.
- **Erledigt** (Ticket-Endpunkte im Portal): unter `/api/portal/registration/{id}/ticket`. `GET /own` liefert die eigenen Tickets mit `token` für den QR-Code, `GET` alle Tickets für den Veranstalter ohne `token`. `PUT /{ticketId}/name` und `DELETE /{ticketId}` (einzelnes Ticket zurückgeben, die Anmeldung wird um eine Person kleiner) gehen für eigene Tickets und für den Veranstalter. `GET|PUT /settings`, ändern darf nur der Veranstalter. Ein eingechecktes Ticket lässt sich nicht zurückgeben.
- **Erledigt** (Plätze verkleinern): `maxGuestAmount` lässt sich nicht unter die Zahl der gültigen Tickets senken, das Backend antwortet mit 400 und speichert nichts. Die Absagefrist rechnet mit der Uhrzeit des Events in deutscher Zeit.
- **Erledigt** (Tickets im Portal, Teil 1): Beim Anlegen und Bearbeiten gibt es unter „Sonstiges“ die Wahl „Offen“ oder „Tickets“. Mit Tickets heißt der Knopf auf der Event-Seite „Tickets buchen“, nach dem Buchen öffnet sich `/event/tickets/:id` („Meine Tickets“) mit QR-Code, Namen je Ticket und Rückgabe einzelner Tickets direkt auf der Seite. Den QR-Code zeichnet `lib-qr-code` im Browser (Paket `qrcode-generator`), das Token geht an keinen fremden Dienst.
- **Erledigt** (Ticket-Einstellungen im Formular): Warteliste, Absagefrist und Einlasszeit stehen unter der Wahl „Tickets“, im Portal und in der Admin-App. Sie werden mit dem Event gespeichert (`RegistrationChangeRequest.ticketSettings`, `null` lässt die gespeicherten Werte unverändert) und kommen mit `RegistrationInfo.ticketSettings` zurück. Beim Kopieren werden sie übernommen.
- **Erledigt** (Tickets in „Meine Anmeldungen“): Der Knopf „2 Tickets“ ersetzt dort „Details“ und führt zu „Meine Tickets“. Die Zahl (`EventSearchEntry.ownTickets`) zählt die Suche direkt in der Datenbank, der Suchindex ist unverändert.
- **Erledigt** (Einlass-Endpunkte): `TicketCheckInService`, nur für den Veranstalter des Events. `POST …/ticket/check-in` mit `code` (Token aus dem QR-Code, Ticketcode oder nur die Nummer) antwortet immer mit 200 und dem Ergebnis `CHECKED_IN`, `ALREADY_CHECKED_IN`, `NOT_VALID` oder `UNKNOWN`, dazu Ticket ohne `token`, buchende Person, „Ticket 1 von 3“ und den Zählerstand. `GET …/ticket/check-in` liefert nur den Zählerstand, `DELETE …/ticket/{ticketId}/check-in` nimmt einen Check-in zurück. Gäste können eingecheckte Tickets nicht mehr absagen. `checkedIn` ist UTC. Das Token steht nicht mehr im Audit-Log.
- **Erledigt** (Scanner-Seite): `/event/admission/:id`, erreichbar über den Knopf „Einlass“ auf der Event-Seite (`EventInfo.canScanTickets`). `lib-qr-scanner` (`libs/ui`) liest den QR-Code im Browser (Paket `jsqr`, erst bei Bedarf geladen), das Kamerabild verlässt das Gerät nicht. Ohne Kamera geht die Suche nach Name oder Code. Die Kamera braucht HTTPS.
- **Erledigt** (Rolle für Helfer): `ticket.scan` an der Site erlaubt Einchecken, Zurücknehmen und die Ticketliste für alle veröffentlichten Events mit einem Venue dieser Site. Das Event-Modul kennt dafür nur `TicketScanPermission`, umgesetzt in `EventVenueTicketScanPermission`. Einstellungen und Rückgabe bleiben beim Veranstalter.
- **Erledigt** („Tickets & Einlass“): `/event/ticket-overview/:id` für den Veranstalter mit Kennzahlen, gefilterter Ticketliste, CSV-Export und Einstellungen. Erreichbar über die Event-Seite und „Teilnehmer verwalten“. `POST /api/portal/registration/{id}/ticket/revoke` storniert eine Auswahl, jeder Gast bekommt nur eine Nachricht. Eingecheckte Tickets lassen sich erst nach dem Zurücknehmen des Check-ins stornieren. `downloadCsv` (`libs/shared`) entschärft Formeln, die Gästeliste nutzt es mit.
- **Erledigt** (Verlauf der Check-ins): Balken je 5 Minuten auf derselben Seite, berechnet im Portal aus der Ticketliste (`getCheckInHistory`). Höchstens 12 Balken, sonst wächst der Schritt auf bis zu 60 Minuten. Noch frühere Check-ins nennt ein Hinweis.
- **Erledigt** (Höchstzahl): `ticket_settings.max_per_registration` (V4), leer heißt `maxParticipantSize` (10). Gilt für Gäste mit und ohne Konto, nicht wenn der Veranstalter einträgt. Bestehende größere Anmeldungen bleiben und dürfen nur kleiner werden. Das öffentliche Event liefert `maxPerRegistration` für den Dialog der Freigabeseite.
- **Erledigt** (Buchen in drei Schritten): `/event/booking/:id` ersetzt bei Events mit Tickets das Anmeldefenster, auch aus dem Finder. Schritte: Anzahl, Namen und Datenschutz, danach „Meine Tickets“ mit Bestätigung. Auf der Warteliste entfällt die Namenseingabe, weil es noch keine Tickets gibt. Ändern geht weiter über das Fenster.
- **Erledigt** (Datenschutz-Bestätigung): `participant.privacy_confirmed` (V1) hält den Zeitpunkt, an dem ein Gast die Hinweise bestätigt hat. Pflicht beim ersten Buchen von Tickets durch den Gast selbst (`ParticipateRequest.privacyConfirmed`, sonst 400), leer bei Eintrag durch den Veranstalter, bei Anmeldungen ohne Tickets. Bei Gästen ohne Konto ist es der Zeitpunkt der Anfrage.
- **Erledigt** (Tickets per Mail und PDF): `TicketPdfService` erzeugt eine Seite je Ticket (`templates/ticket-v1.vm`), im Portal über `GET …/ticket/own/pdf`. `TicketMailService` schickt PDF, Kalendereintrag und Storno-Link beim Buchen, beim Ändern, beim Nachrücken und wenn Tickets nachträglich eingeschaltet werden. Die Mail `registration.participant.tickets` ersetzt für den Gast `registration.participant.accepted` und geht ohne Kopie an die Admin-Adresse. Fehlt die Vorlage im Backoffice, kommt beim Buchen die bisherige Mail. Entwurf: `templates/registration.participant.tickets.html`.
- **Erledigt** (Storno per Link): `participant.cancel_token` (UUID, V1) führt ohne Anmeldung zu `/external/ticket/{token}`. Dort lassen sich einzelne oder alle Tickets zurückgeben, das Öffnen allein ändert nichts. Es gilt dieselbe Absagefrist wie im Portal. Endpunkte: `GET /api/external/ticket/{token}` und `POST …/cancel`. Sind alle Tickets zurückgegeben, ist der Link ungültig.
- **Erledigt** (Namen beim Buchen): Die Namen gehen mit der Buchung raus (`ParticipateRequest.names`), damit sie im PDF stehen. `POST …/ticket/return` gibt mehrere eigene Tickets auf einmal zurück, damit nur eine Mail rausgeht.
- **Behoben**: Wer einen Teil seiner Plätze abgab, während andere warteten, verlor seinen ganzen Platz an die Warteliste (`ParticipantCrudService.change`).
- **Erledigt** (Tickets für Gäste ohne Konto): `/external/event/:id/booking` mit den Schritten Anzahl, Daten, Bestätigen; Events ohne Tickets behalten das Anmeldefenster. `participant_external` (V1) hat dafür `names`, `privacy_confirmed` und `places_held`. Die Anfrage läuft bei Events mit Tickets nach 30 Minuten ab, sonst nach 24 Stunden, und lässt sich danach nicht mehr bestätigen. Eine neue Anfrage nach 10 Minuten ersetzt die alte. Datenschutzhinweise ohne Login: `/external/privacy`, `GET /api/external/settings/terms`.
- **Erledigt** (gehaltene Plätze): `ParticipantHoldService` zählt offene Anfragen mit `places_held`. Sie fehlen bei den freien Plätzen (`RegistrationInfo.heldPlaces`, Suche, öffentliches Event) und gehen nicht an die Warteliste. Gehalten wird nur, was bei der Anfrage frei ist. `ExternalParticipantExpireService` räumt alle 5 Minuten auf und lässt danach die Warteliste nachrücken.
- **Behoben**: Die Mail `external.participant.create` nannte das Ablaufdatum in UTC statt in deutscher Zeit. Sie geht jetzt ohne Kopie an die Admin-Adresse, weil sie Link und Code enthält.
- **Behoben**: Rund um Silvester stand in Mails das falsche Jahr (`RangeUtils`, Format `YYYY`). Ein falscher Bestätigungscode wird jetzt geleert, vorher zählte jede Ziffer beim Korrigieren als neuer Versuch. Der Code lässt sich mit Strg+V einfügen. Die External-App schickt die gewählte Sprache mit, damit Mail und Link dazu passen.
- **Erledigt** (Tickets in der Admin-App): Die Event-Seite zeigt bei Events mit Tickets Zahlen und Ticketliste, eine Auswahl lässt sich nach Rückfrage stornieren. Endpunkte: `GET /api/backoffice/registration/{id}/ticket` und `POST …/revoke`, beide mit `registration.admin`. Die Liste ist `lib-ticket-list` in `libs/ui`, das Portal nutzt sie auch. Einchecken geht nur im Portal.
- **Erledigt** („Einlass ab“): Die Event-Seite im Portal und die Freigabeseite zeigen bei Events mit Tickets und Einlasszeit „Einlass ab 17:30“ unter dem Datum, sonst wie bisher „Wann“.
- **Erledigt** (Eingang und Scannen ohne Venue): `ticket.entrance` speichert beim ersten Scan den Eingang (`TicketCheckInRequest.entrance`, optional). Der Scanner merkt sich die Eingabe je Event im Browser. Bei Events ohne Venue reicht `ticket.scan` an irgendeiner aktiven Site, mit Venue zählt nur dessen Site.
- **Erledigt** (Sitzplätze, Backend): `event_venue.seat_selection` ist `OFF`, `OPTIONAL` oder `REQUIRED` und wird mit `PUT /api/portal/event/{id}/venue` gesetzt. `GET /api/portal/event/{id}/place` liefert Plan und Belegung, `POST …/place/hold` hält Plätze 5 Minuten und nennt schon vergebene, `DELETE …/place/hold/{token}` gibt sie frei. Gebucht wird mit `ParticipateRequest.seatHoldToken`. Das Event-Modul kennt nur `TicketPlaceHandler`, umgesetzt in `EventPlaceService`. Bei Pflichtplatz bekommen Nachrücker und vom Veranstalter Eingetragene automatisch Plätze (`SeatFinder`, möglichst nebeneinander). Sind Plätze vergeben, sind Bestuhlung, Venue, Raum und Site gegen Löschen gesperrt.
- **Erledigt** (Platzwahl im Formular): `lib-event-change-registration` zeigt bei einem Venue die dritte Wahl „Tickets + Plätze“, dazu Bestuhlung und Zahl der Plätze (`capacities` in `EventVenueOption`, `capacity` in `EventVenueInfo`). Die Regeln stehen in `seat-selection.model.ts`. Bei Pflichtplatz sperrt das Formular mehr Teilnehmer als Plätze. Sind Plätze vergeben (`placesBooked`), sind Ort, Bestuhlung und das Ausschalten der Tickets gesperrt, eine Kopie des Events nicht.
- **Erledigt** (Platzwahl beim Buchen): `lib-event-booking-place`, `EventPlaceStore` und `lib-seat-map` liegen in `libs/ui` und werden vom Portal und der Freigabeseite genutzt, die Endpunkte kommen über `EVENT_PLACE_API`. Der Store hält die Auswahl, zeigt die Restzeit (`SeatHold.secondsLeft`) und gibt Plätze beim Verlassen oder nach dem Neuladen frei. Gäste ohne Konto: `/api/external/event/{id}/place`, `participant_external.seat_hold_token` (V1) verlängert die Plätze auf 30 Minuten bis zur Bestätigung.
- **Erledigt** (Platz auf dem Ticket): `Ticket.place` mit Art, Block und Bezeichnung kommt über `TicketPlaceHandler.getPlaces`, ohne Platzwahl am Event ist es leer. Angezeigt auf dem eigenen Ticket, im PDF, in der Mail (`content.places`), auf der Rückgabeseite, beim Einlass, in der Ticketliste und im CSV. „Tickets & Einlass“ zeigt die Belegung nach Block.
- **Erledigt** (Vorreservierung, Backend): `/api/portal/event/{eventId}/reservation` zum Anlegen, Ändern und Löschen, `/{id}/place` setzt die Plätze, `/{id}/fill` verteilt automatisch. Vorreservierte Plätze zählen über `TicketPlaceHandler.getReservedPlaces` als belegt, auch bei Teilnehmerzahl, Warteliste und Suche. Werden sie frei, rückt die Warteliste nach.
- **Erledigt** (Vorreservierung, Portal): Seite `/event/reservation/{id}`, erreichbar über „Tickets & Einlass“. Änderungen werden sofort gespeichert. `/{id}/ticket` stellt die Plätze einer Gruppe als Tickets an eine Kontaktperson aus, die Tickets tragen den Gruppennamen. Hat die Person schon Tickets, kommen die neuen dazu; steht sie auf der Warteliste, wird abgelehnt.
- **Erledigt** (Schnelleingabe der Reihen): Im Layout-Editor der Admin-App legt „Plätze je Reihe“ alle Reihen eines Blocks auf einmal fest. Vorhandene Reihen werden angepasst, Plätze behalten ihre Id und Platzart.
- **Erledigt** (Bühne im Layout): Blockart `STAGE` mit den Spalten `width` und `height` in `venue_layout_block` (V4). Im Raumplan der Admin-App lässt sie sich verschieben, drehen und in der Größe ändern, sie hat keine Plätze und keine Kapazität.
- **Erledigt** (Gruppen je Site, Backend): `group_site` (V4) ordnet eine Gruppe höchstens einer Site zu. Gruppen ohne Site sehen wie bisher alle mit der Keycloak-Rolle `group.read`. Gruppen mit Site sehen ihre Mitglieder und alle mit `group.read` an der Site, mit `visible_for_all` auch alle mit der Keycloak-Rolle. Ist die Site nicht aktiv, sehen sie nur die Mitglieder. Die Regeln stehen in `GroupAccessService`. `group.manage` erlaubt zusammen mit `group.read` das Anlegen, Ändern und Löschen und die Verwaltung der Mitglieder; hängt ein Berechtigungs-Set an der Gruppe, bleiben Mitglieder und Status bei Leitung und Gastgebern. Endpunkte: `POST /api/portal/group/site/{siteId}`, `PUT|DELETE /api/portal/group/{id}/site`, `GET|PUT|DELETE /api/backoffice/site/{id}/group`. Danach den Suchindex `group` neu aufbauen.
- **Erledigt** (Gruppen je Site, Admin-App): Die Seite „Sites“ hat einen Bereich „Gruppen“ (`site-group-list`) zum Zuordnen, Entfernen und für „Für alle sichtbar“. Gehört eine Gruppe schon zu einer anderen Site, wird vor dem Verschieben gefragt.
- **Erledigt** (Gruppen im Portal): Übersicht `/team` mit Suche, „Meine Gruppen“ und Beitrittsanfrage. Details, Mitglieder und Bearbeiten laufen für Gruppen unter `/team/…` mit denselben Komponenten wie Hauskreise (`getGroupScope` wählt Adresse und Texte). Der Menüpunkt `team` erscheint mit `group.read` oder mit Zugriff über eine Site (`GroupMenuPermissionProvider`).
- **Erledigt** (Verwaltung der Gruppen im Portal): Gründen und Bearbeiten unter `/team/create` und `/team/edit/:id` mit Art, Site und „Für alle sichtbar“. Verwalter einer Site gründen dort Gruppen, nehmen Anfragen an und ändern Rollen, ohne Mitglied zu sein. `GET /api/portal/group/site` liefert die Sites zur Auswahl.
- **Erledigt** (Einladungslink für Gruppen): Tabelle `group_invitation` in V4, `GroupInvitationService`, Seite `/team/invitation/:token`. Ein Link je Gruppe, 14 Tage gültig. Er gilt nur, solange die Gruppe aktiv ist und die einladende Person noch Mitglieder aufnehmen darf.
- **Erledigt** (Termine für Gruppen, Backend): Tabellen `appointment`, `appointment_invitation` und `group_appointment` in V4. Allgemeiner Baustein in `core/base/appointment`, Verbindung zu Mitgliedern und Raumbuchung in `core/module/group/appointment`. Endpunkte unter `/api/portal/group/{id}/appointment`. Mails und Erinnerungen fehlen noch.
- **Erledigt** (Termine für Gruppen, Portal): Bereich „Deine Einladungen“ bzw. „Termine & Rückmeldungen“ auf der Detailseite von Gruppen und Hauskreisen, eigene Seite unter `/team/appointment/:id` und `/group/appointment/:id`. Beginn und Frist gelten in Ortszeit (`TimeProvider.localNow()`).
- **Erledigt** (Mails zu Terminen der Gruppen): Einladung, neue Zeit, Absage, fehlende Antwort und Erinnerung (`group.appointment.invited`, `.moved`, `.canceled`, `.asked`, `.reminder`). `GroupAppointmentReminderService` läuft alle 15 Minuten. Die Vorlagen müssen im Backoffice hinterlegt werden.
- **Erledigt** (E-Mail an die Gruppe): `GroupMailService` und Seite `/team/mail/:id` bzw. `/group/mail/:id`. Empfänger sind alle, die Verantwortlichen oder ein Teil der Eingeladenen eines Termins. Ersetzt den `mailto`-Link auf der Mitgliederseite. Anhänge aller Mails liegen einmal in `mail_attachment` (V1) und werden nach 30 Tagen gelöscht. `frontend/nginx.conf` lässt für diesen Endpunkt 8 MB zu.
- **Erledigt** (Kinder & Jugend, Backend): Modul `core/module/kids`, Endpunkte unter `/api/portal/kids`. Eine Altersgruppe ist eine Gruppe vom Typ `KIDS` mit Alter, Raum und Aufgaben (`kids_group`, Aufgaben aus `responsibility`). `POST /{id}/day` plant Sonntage im Wochenabstand, vorhandene Tage bleiben. Jeder Gottesdienst ist ein `appointment` ohne Eingeladene, darum gehen beim Planen keine Mails raus. Tage haben Thema, Programm, Hinweis, Ausfall und eigene Links, nach Beginn lässt sich die Anzahl der Kinder eintragen. `kids_assignment` nutzt die Einteilung.
- **Erledigt** (Kinder & Jugend, Portal): Seiten unter `core/kids` (`/kids`, `/kids/details/:id`, `/kids/plan/:id`, `/kids/edit/:id`). Den Menüpunkt vergibt `KidsMenuPermissionProvider` an aktive Mitglieder und Verantwortliche einer eingerichteten Altersgruppe. `portal-group-references` nimmt statt der Gruppen-id eine `ReferenceSource`, darum nutzen Gruppe und Tag dieselbe Linkliste. Gottesdienste aus dem Kigo-Plan stehen nicht in den Terminen der Gruppenseite.
- **Erledigt** (Mitarbeiter-Abfrage): `KidsPollService`, Endpunkte `GET/POST /api/portal/kids/{id}/poll` und `POST …/poll/reminder`, Seite `/kids/poll/:id`. Die Abfrage lädt alle aktiven Mitglieder zu den Terminen des Zeitraums ein, ohne neue Tabelle. Statt einer Mail je Termin geht eine Sammelmail raus (`kids.poll.started`, `kids.poll.asked`). Wiederholtes Starten fragt nur, wer oder was noch fehlt. Mitglieder sehen Zusagen und Reserve mit Namen, Absagen und Offene nur die Verantwortlichen.
- **Erledigt** (Einteilung): `KidsAssignmentService` auf `kids_assignment`, Endpunkte `…/service/{appointmentId}/candidate` und `…/assignment`, Oberfläche `portal-kids-assignments` in der Tagesansicht. Wer nach der Einteilung absagt, bleibt sichtbar und zählt nicht mehr mit. Endet die Mitgliedschaft, entfallen die kommenden Einteilungen (`KidsMemberHandler`).
- **Erledigt** (Mails an Eingeteilte): `KidsAssignmentMailService`. `POST /api/portal/kids/{id}/assignment/notification` schickt jeder Person eine Mail mit ihren neuen Einteilungen (`kids.assignment.notified`), die Erinnerung (`kids.assignment.reminder`) geht zwei Tage vorher ab 9 Uhr raus. Die Zeitpunkte stehen in `kids_assignment.notified` und `reminded`.
- **Erledigt** (Übersicht der Besetzung): `GET /api/portal/kids/staffing` liefert für vier Wochen Zahlen ohne Namen über alle lesbaren Altersgruppen, nur für aktive Mitglieder und Verantwortliche einer Altersgruppe. Anzeige auf `/kids` mit `portal-kids-staffing` und einem Hinweis auf die nächste Lücke.
- **Erledigt** (Abwesenheiten): `core/base/absence` mit Tabelle `account_absence` (V4), Endpunkte unter `/api/portal/account/absence` nur für die eigene Person, die Notiz verlässt sie nicht. `KidsAbsenceService` ordnet Abwesenheiten den Gottesdiensten zu: Abwesende bekommen weder Abfrage-Mail noch Erinnerung, wenn sie an allen betroffenen Gottesdiensten weg sind. Eine gegebene Antwort gilt trotzdem. Oberfläche `portal-account-absences` auf der Abfrageseite.
- **Erledigt** (Lieder, Backend): `core/module/song` mit `song`, `song_tag` und `song_reference` (V4), Pflicht sind nur Titel und Autor. Endpunkte unter `/api/portal/song`, Links laufen über `reference`. Neue Rollen an der Site: `song.read` und `song.manage` (schließt Ansehen ein). Eine Site mit Liedern lässt sich nicht löschen.
- **Erledigt** (Lieder, Portal): Seite `/song` mit Liste links und gewähltem Lied rechts (`?song=<id>`, `?song=new` zum Anlegen), auf dem Handy nacheinander. Suche nach Titel, Autor, Tonart und Schlagwort. Links nutzen `portal-group-references`. Menüpunkt `song` im Modul `site`, sichtbar über `SongMenuPermissionProvider`.
- **Erledigt** (Ablauf, Backend): `core/module/song/program` mit `program_item` (V4), Einträge sind Lieder oder freie Punkte, Tonart je Ablauf änderbar. Endpunkte unter `/api/portal/group/{id}/appointment/{appointmentId}/program`, jede Änderung liefert den ganzen Ablauf zurück. Ansehen dürfen aktive Mitglieder, bearbeiten wer die Termine verwaltet, Lieder auswählen braucht zusätzlich `song.read`. Gottesdienste der Altersgruppen haben keinen Ablauf. `SongInfo.lastSung` kommt aus vergangenen, nicht abgesagten Terminen.
- **Erledigt** (Ablauf, Portal): Seite `/team/program/<Gruppe>/<Termin>` (`core/song/program`), Einstieg über „Ablauf & Lieder“ am Termin. Mitglieder sehen den Knopf erst, wenn etwas geplant ist (`programItems` am Termin). Die Leitung fügt Lieder und Punkte hinzu, sortiert, ändert Tonart, Uhrzeit und Notiz. Die Liederliste zeigt „Zuletzt gesungen“.
- **Erledigt** (Besetzung, Backend): `group_task` (V4) sagt je Gruppe, welche Aufgabe wie oft gebraucht wird, und ersetzt `kids_group_task`. `group_assignment` hält fest, wer an einem Einsatz was macht. `group_appointment.type` ist `GENERAL`, `SERVICE` oder `REHEARSAL`, Einsatz und Probe gibt es nur bei Teams. Endpunkte: `GET|PUT /api/portal/group/{id}/task` und `PUT …/appointment/{appointmentId}/assignment/{accountId}`, der Termin liefert `tasks` und für die Leitung `unassigned`. Den Ablauf gibt es nur noch beim Einsatz, die Art lässt sich im Terminformular wählen.
- **Erledigt** (Minutenprogramm, Backend): `core/module/worship` mit `worship_service`, `worship_service_person`, `worship_service_settings` und `worship_service_recipient` (V4), Endpunkte unter `/api/portal/service`. `program_item` hängt jetzt am Gottesdienst (`service_id`) statt am Termin, die alten Endpunkte unter `…/appointment/{appointmentId}/program` gibt es nicht mehr. Teams hängen über `group_appointment.service_id` am selben Gottesdienst. Einträge mit `start` sind Vorlauf, bei allen anderen ergibt sich die Uhrzeit aus Beginn und Minuten. `song.duration` wird übernommen, wenn keine Minuten angegeben sind. Neue Rollen an der Site: `service.read` und `service.manage`. Die Leitung eines verknüpften Teams ändert nur Lieder. `WorshipMailService` prüft alle 15 Minuten, was fällig ist, und verschickt jedes Programm automatisch höchstens einmal. Der Text der Mail steht im Code, eine Vorlage im Backoffice braucht sie nicht. Die Ablauf-Seite liegt jetzt unter `/service/<Gottesdienst>`, der Gottesdienst wird im Terminformular gewählt.
- **Erledigt** (Minutenprogramm, Portal): `core/worship` mit Übersicht `/service`, Formular `/service/create` (`?copy=<id>` nimmt einen Gottesdienst als Vorlage) und `/service/edit/<id>`, Versand unter `/service/settings` (`?site=<id>`). Die Ablauf-Seite `/service/<id>` zeigt zusätzlich Eckdaten, Excel und den Stand des Versands. Zuständige sind freiwillig, leere Zeilen fallen beim Speichern weg. Den Menüpunkt `service` sehen alle mit `service.read` oder `service.manage` an einer Site und wer in einem kommenden Gottesdienst mit Konto eingetragen ist (`WorshipMenuPermissionProvider`).
- **Erledigt** (Modul für Lobpreis, Kinder & Jugend und Gottesdienst): `WorshipModule` (Schlüssel `worship`) mit den Unterpaketen `core/module/worship/kids`, `…/song` und `…/service`; die früheren Pakete `core/module/kids` und `core/module/song` gibt es nicht mehr. Ausgeschaltet sind `/api/portal/kids`, `/song` und `/service` gesperrt, die Menüpunkte weg, und weder Kigo-Mails noch das Minutenprogramm gehen raus. Kinder & Jugend braucht zusätzlich `group`, Lieder und Gottesdienste `site`. Gruppen, Termine und Besetzung laufen weiter. Einsätze behalten ihren Gottesdienst, auch wenn sie währenddessen geändert werden.
- **Erledigt** (Besetzung im Portal und Antwort per Link): `portal-group-tasks` auf der Seite der Gruppe, `portal-group-lineup` am Einsatz. `PUT /api/portal/group/{id}/appointment/{appointmentId}/assignment` nimmt jetzt eine Liste mit Personen und Aufgaben, nur wer andere Aufgaben hat, bekommt eine Mail (`group.appointment.assigned`). `appointment_invitation.token` (V4) ist der persönliche Link, `GET /api/external/appointment/{token}` und `PUT …/answer` gehen ohne Login, Seite `/external/appointment/{token}`. Der Link gilt, solange die Person eingeladen ist.
- **Mails zu Gruppenterminen** gehen einzeln an jede Person, weil Link und Aufgaben persönlich sind, und deshalb nicht mehr an Abos dieser Mail-Typen oder als Kopie an die Admin-Adresse. Ohne `url.share` zeigt der Link wie bisher ins Portal.
- **Vorlagen:** `templates/group.appointment.assigned.html` ist neu, `invited`, `asked`, `reminder` und `moved` zeigen zusätzlich `tasks`. Alle fünf müssen in der Datenbank nachgezogen werden.
- **Erledigt** (Ablauf und Kigo-Abfrage per Link): `GET /api/external/appointment/{token}` liefert `program`, wenn der Termin an einem aktiven Gottesdienst mit Einträgen hängt und `worship` und `site` an sind. `GET /api/external/kids/{token}` und `PUT …/answer/{appointmentId}`, Seite `/external/kids/:token`, zeigen die Gottesdienste der eigenen Altersgruppe ohne Namen anderer. `KidsLinkService` nutzt die Token der Einladungen, Kigo-Mails gehen einzeln raus. Persönliche Links gelten nur für aktive Mitglieder.
- **Erledigt** (Antwort per Knopf in der Mail): `invited`, `asked` und `moved` haben die Knöpfe Dabei, Vielleicht (nur bei `maybeAllowed`, im Formular jetzt vorbelegt) und Nicht dabei. Sie öffnen `/external/appointment/{token}?answer=…`, erst die Seite speichert. Zeilenumbrüche der Nachricht bleiben in der Mail erhalten. Wer den Termin anlegt, bekommt die Einladung ebenfalls. Die Vorlagen `group.appointment.*` müssen in der Datenbank nachgezogen werden.
- **Erledigt** (Personen per E-Mail aufnehmen): `POST /api/portal/group/{id}/member/account` legt über `AccountCrudService.getOrCreate` bei Bedarf ein Konto ohne Login an, `DELETE …/member/{memberId}` entfernt Mitglieder, nie die letzte Leitung. Aufnehmen geht nur in aktiven Gruppen mit Site (`canAddMembers`), damit niemand über eine selbst angelegte Gruppe Mails an Fremde auslöst. Vorlage `templates/group.member.added.html` ist neu und muss in die Datenbank.
- **Erledigt** (Kontostatus): `account` hat `status` (`NEW`, `CONFIRMED`, `INACTIVE`, `DISABLED`), `confirmed` und `confirmed_by` (V1). `AccountFilter` lehnt im Portal und Backoffice alle Anfragen ohne `email_verified = true` und von gesperrten Konten mit 403 und einem Code ab, die Apps zeigen dazu `lib-account-denied`. `AccountInactiveJob` setzt nachts Konten auf `INACTIVE`, die sich 90 Tage nicht angemeldet haben (Einstellung `account.inactive-days`), der nächste Login hebt das auf. Gesperrte Konten bekommen keine Mails und ihre persönlichen Links gelten nicht. Backoffice: `GET /api/backoffice/account/review?status=`, `PUT …/confirmed`, `PUT …/{id}/disabled`, Seite `/account/review`.
- **Erledigt** (Adresse erst nach Freigabe): `participant.trust` (`OPEN`, `ACCEPTED`, `KNOWN`) und `review_token`, `location.public_address` (alles V1). Unbestätigte Konten sehen bei Events nur PLZ und Ort, auch in Suche, Mails, Kalender und Ticket. Der Veranstalter bekommt `registration.participant.review` mit drei Knöpfen (`/external/participant/{token}`) oder antwortet in der Teilnehmerliste. Die Freigabe gilt nur für dieses Event. Wird das Konto bestätigt, sind offene Anmeldungen automatisch angenommen. Events in einem Raum einer Site haben eine öffentliche Adresse und brauchen keine Frage. „Persönlich bekannt bei“ ist im Backoffice nur ein Hinweis.
- **Erledigt** (Sperrgrund): `account.disabled_reason` und `disabled_note` (V1), nur im Backoffice lesbar. Entsperren löscht beides.
- **Erledigt** (Keycloak im Backoffice): Reiter „Zugang“ am Benutzer, `/api/backoffice/account/{id}/idp`. Ändert Name, E-Mail und Gruppen, verschickt Bestätigungs- und Passwortmail und meldet überall ab. Sperren und Entsperren gehen an Keycloak weiter. Konfiguration: `keycloak.url`, `keycloak.realm`, `keycloak.client-id`, `keycloak.client-secret` und `keycloak.groups` (Pfade der Gruppen, die geändert werden dürfen). Ohne Konfiguration ist der Reiter ohne Funktion. Der Client braucht einen Service-Account mit den Rollen `view-users`, `manage-users` und `query-groups` aus `realm-management`, ab Keycloak 26.8 zusätzlich den Client-Scope `kc-admin-api`. Eine geänderte E-Mail gilt lokal ab der ersten Anmeldung mit bestätigter Adresse.
- **Erledigt** (QR-Code vor Ort): `site_visit_code` und `site_visit` (V4). Backoffice auf der Seite Sites: Code erstellen, erneuern, ausschalten und als Aushang (PDF) laden, `/api/backoffice/site/{id}/visit-code`. Der Code öffnet `<url.portal>/visit/{token}` und meldet den Scan über `PUT /api/portal/visit/{token}`. Gespeichert wird je Site nur der letzte Scan und nur bei noch nicht bestätigten Konten. Archivierte Sites nehmen keine Scans an.
- **Erledigt** (Einsätze): `GET /api/portal/lineup` und Seite `/lineup` zeigen die Termine aller Teams mit einer Besetzung, ohne neue Tabelle. Den Menüpunkt vergibt `GroupMenuPermissionProvider`.
- **Erledigt** (Statistik und PDF): `GET /api/portal/song/usage?from=` mit der Seite `/song/statistic`, `GET /api/portal/service/{id}/pdf` mit der Vorlage `worship-plan-v1.vm`.
- **Erledigt** (Links in die Nextcloud): `song_folder` (V4) hält je Site Ordner-Links über `reference`, Endpunkte unter `/api/portal/song/site/{siteId}/folder`. Die E-Mail an die Gruppe übernimmt Links aus der Linksammlung per Klick in den Text.
- **Erledigt** (Musikteam im Kigo): `core/module/worship/music` mit `kids_music` und `kids_song` (V4), Endpunkte unter `/api/portal/kids/music`, Seite `/kids/music/<Site>`. Das Team wählen Verwalter der Site und Leitungen der Altersgruppen, Lieder und Versand verwaltet auch die Leitung des Musikteams. Lieder hinzufügen braucht `song.read`. `KidsMusicMailService` prüft alle 15 Minuten, was fällig ist, und verschickt je Termin höchstens einmal automatisch. Der Text steht im Code.
- **Vor dem Ausrollen:** Die Vorlagen `registration.participant.review` (neu), `registration.participant.accepted`, `registration.participant.tickets` und `event.reminder` in die Datenbank übernehmen und den Suchindex `event` neu aufbauen.
- **Vor dem Ausrollen:** Der Token muss `email_verified` enthalten (Client-Scope `email`), sonst kommt niemand mehr rein.
- **Gesamtplan** nach Phasen: `plans/komplettplan.md`.
- **Offen**: Plätze, Ticket-Übersicht für Veranstalter, Rolle `site.admin` in Keycloak anlegen.

## Backoffice im Black Forest Design System

- **Rahmen**: `admin-board` zeichnet Seitenkopf, Werkzeugzeile und Inhalt für alle Seiten, das Symbol kommt aus dem Menü (`DashboardService.getEntry`). `lib-app-layout` kennt dafür `sections` und `badges`, das Portal nutzt beides nicht.
- **Übersicht** (`shared/start`): offene Aufgaben über `OpenTaskService` (neue Konten, offene Fehler, fehlgeschlagene Mails), nur mit dem passenden Recht. Keine eigenen Endpunkte.
- **Konten prüfen**: `GET /api/backoffice/account/review` kann zusätzlich `search` (Name oder E-Mail).
- **Sites**: Reiter statt einer langen Seite.
- **Benutzerliste**: Person (Name und E-Mail), Benutzername, Telefon und ein Menü je Zeile, auf dem Handy nur Person und Menü. „Benutzer bearbeiten“ lädt Konto und Profil vor dem Speichern, damit Sprache, Geburtsdatum, Webseite und Benutzername erhalten bleiben.
- **Rückfragen**: Löschen und Absagen laufen über `ConfirmService`.
- **Veranstaltungen**: Bearbeiten auf einer eigenen Seite (`event-editor`), Teilnehmer inline.
- **Kategorien und Zielgruppen**: gemeinsame Tafel `shared/label-board`.
- **Konto löschen**: geht nur, solange keine Daten mehr daran hängen. Sonst bleibt das Sperren.

## Schwarzes Brett

- **Backend**: `core/module/notice` (Schlüssel `notice`, braucht `site`) mit `notice` und `notice_report` (V4), Endpunkte unter `/api/portal/notice`. Status: `REQUESTED`, `PUBLISHED`, `REJECTED`, `DONE`, `EXPIRED`. Jede Änderung am Inhalt führt zurück zu `REQUESTED`. `NoticeExpireService` prüft stündlich, was nach 30 Tagen abläuft.
- **Rechte**: Jedes Inserat hängt an einer aktiven Site (`notice.site_id`). `notice.manage` gilt nur für die Inserate dieser Site, auch bei Mails und Meldungen. `GET /api/portal/notice/access` liefert die wählbaren Sites. Archivierte Sites sind ausgeblendet, beim Löschen einer Site verschwinden ihre Inserate. Unbestätigte Konten bekommen Name und Telefon nicht ausgeliefert und können nicht schreiben.
- **Kontakt**: `POST …/{id}/message` geht als Mail raus. Die Adresse des Inserats sieht niemand, die Antwortadresse ist die der schreibenden Person.
- **Portal**: `core/notice` mit `/notice`, `/notice/own`, `/notice/create`, `/notice/edit/<id>` und `/notice/requests`. Das gewählte Inserat steht in `?notice=<id>`.

## Abweichungen vom Design (Phase 12)

- **Gruppe als Veranstalter**: `group_event` (V3), höchstens eine Gruppe je Event. Die Gruppe kennt das Event, nicht umgekehrt. `GET|PUT|DELETE /api/portal/group/event/{eventId}/host`, Auswahl über `GET /api/portal/group/event/host`. Setzen darf der Veranstalter, wenn er die Gruppe leitet. Listen, Mails und Plakat nennen weiter die Person.
- **Veranstaltungen einer Gruppe**: Besucher sehen die der Gruppe, Mitglieder zusätzlich die der Mitglieder.
- **Links für Besucher**: `group_reference.published` (V3), `PUT /api/portal/group/{id}/reference/{referenceId}/published`.
- **Eigene Anmeldung in der Suche**: `EventSearchEntry.ownParticipation` kommt je Seite aus der Datenbank, der Index bleibt gleich.
- **Teilnehmer entfernen**: `POST /api/portal/registration/{id}/participant/{participantId}/cancel` mit `message` und `notify`. Der Grund steht in `registration.participant.declined`.
- **Plakat**: `GET /api/portal/event/{id}/pdf?format=A4|A5|SQUARE`. A5 ist das verkleinerte A4, das Quadrat ein PNG mit 1080 × 1080 aus `event-square-v1.vm`.
- **Adressen**: `address.name` (V1), freiwillig.
- **Gruppen im Backoffice**: Seite „Gruppen“ (`/group`, `group.admin`) mit Suche, Stammdaten und Mitgliedern. Dazu `GET /api/backoffice/group/{id}/info`, `GET …/member`, `POST …/member/{accountId}`, `PUT …/member/{memberId}/role` und `DELETE …/member/{memberId}`. Die letzte Leitung lässt sich nicht entfernen. Hängt ein Berechtigungs-Set an der Gruppe, braucht das Ändern der Mitglieder zusätzlich `site.admin`.
- **Statistik im Backoffice**: Seite `/metrics` im aktuellen Design, auch dunkel und auf dem Handy. Tage ohne Aufrufe stehen im Diagramm als 0.
