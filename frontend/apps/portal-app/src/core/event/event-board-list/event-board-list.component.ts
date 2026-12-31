import { Component, computed, inject, input, output, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { DatePipe } from '@angular/common'
import { Router, RouterLink } from '@angular/router'
import { MatBottomSheet } from '@angular/material/bottom-sheet'
import { MatDialog } from '@angular/material/dialog'
import { BreakpointObserver } from '@angular/cdk/layout'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu'
import { MatTooltip } from '@angular/material/tooltip'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { DateTime } from 'luxon'
import { Audience, EventSearchEntry, ParticipantCancelRequest } from '@open-event/core'
import { AudienceService, CategoryService, EventService, RegistrationService } from '@open-event/portal'
import {
  CategoryPickerComponent,
  EventBoardEntry,
  EventBoardListComponent as LibEventBoardListComponent,
  EventDateTileComponent,
  EventGroupHeaderComponent,
  getCategoryStyle,
  groupEventsByPeriod,
  PopoverComponent
} from '@open-event/ui'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { EventBroadcastSheetComponent } from '../../announcement/event-broadcast-sheet/event-broadcast-sheet.component'
import { EventCancelDialogComponent } from '../event-cancel-dialog/event-cancel-dialog.component'
import { EventDeleteDialogComponent } from '../event-delete-dialog/event-delete-dialog.component'
import { EventEditDialogComponent } from '../event-edit/event-edit-dialog.component'
import { EventTextEditDialogComponent } from '../event-edit/event-text-edit-dialog.component'
import { RegistrationCancelDialogComponent } from '../../registration/registration-cancel-dialog/registration-cancel-dialog.component'
import { EventShareLauncher } from '../../share/event-share-launcher'
import { toEventBoardEntry } from '../event-board-entry.mapper'

@Component({
  selector: 'portal-event-board-list',
  templateUrl: './event-board-list.component.html',
  styleUrl: './event-board-list.component.scss',
  imports: [
    LibEventBoardListComponent,
    EventDateTileComponent,
    EventGroupHeaderComponent,
    LoadingBarComponent,
    DatePipe,
    RouterLink,
    MatButton,
    MatIconButton,
    MatIcon,
    MatMenu,
    MatMenuItem,
    MatMenuTrigger,
    MatTooltip,
    TranslatePipe,
    CategoryPickerComponent,
    PopoverComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventBoardListComponent {
  entries = input.required<EventSearchEntry[]>()
  reloading = input.required<boolean>()
  layout = input.required<'cards' | 'rows' | 'calendar' | 'map'>()
  navView = input.required<'all' | 'saved' | 'regs' | 'own'>()
  hasMoreElements = input.required<boolean>()
  nearEnd = output<void>()
  refresh = output<void>()
  resetFilter = output<void>()

  private bottomSheet = inject(MatBottomSheet)
  private dialog = inject(MatDialog)
  private breakpointObserver = inject(BreakpointObserver)
  private router = inject(Router)
  private eventService = inject(EventService)
  private registrationService = inject(RegistrationService)
  private categoryService = inject(CategoryService)
  private audienceService = inject(AudienceService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly mapped = computed(() =>
    this.entries()
      .filter((e) => !this.localCancelled().has(e.id))
      .map((e) => ({ ...toEventBoardEntry(e), bookmarked: this.localBookmarks().get(e.id) ?? e.bookmarked, tickets: this.getTickets(e), ...this.getParticipation(e) }))
  )
  readonly groups = computed(() => groupEventsByPeriod(this.entries()))
  readonly listLayout = computed(() => (this.layout() === 'rows' ? ('rows' as const) : ('cards' as const)))

  private allCatsResource = resource({ loader: (p) => toPromise(this.categoryService.getCategories(0, 100), p.abortSignal) })
  readonly allCategories = computed(() => this.allCatsResource.value()?.content ?? [])

  private allAudsResource = resource({ loader: (p) => toPromise(this.audienceService.getAudiences(0, 100), p.abortSignal) })
  readonly allAudiences = computed(() => this.allAudsResource.value()?.content ?? [])

  private localBookmarks = signal(new Map<number, boolean>())
  private localCancelled = signal(new Set<number>())
  private cancelling = signal(false)

  // Committed overrides — shown in the chip row after saving
  private localCats = signal(new Map<number, string[]>())
  private localAuds = signal(new Map<number, string[]>())

  // Buffered state while picker is open — flushed to backend on Save
  private pendingCats = signal(new Map<number, string[]>())
  private pendingAuds = signal(new Map<number, string[]>())

  readonly savingCat = signal(false)
  readonly savingAud = signal(false)
  readonly publishing = signal(false)

  private activePopover: PopoverComponent | undefined

  // ── Chip row (committed) ───────────────────────────────────────────────────

  entryCats(entry: EventSearchEntry): string[] {
    return this.localCats().get(entry.id) ?? entry.categories
  }

  entryAuds(entry: EventSearchEntry): string[] {
    return this.localAuds().get(entry.id) ?? entry.audiences
  }

  categoryStyle(entry: EventSearchEntry) {
    return getCategoryStyle(this.entryCats(entry)[0] ?? '')
  }

  // ── Picker (pending) ───────────────────────────────────────────────────────

  pendingCatIds(entry: EventSearchEntry): number[] {
    const names = this.pendingCats().get(entry.id) ?? this.entryCats(entry)
    return this.allCategories()
      .filter((c) => names.includes(c.name))
      .map((c) => c.id)
  }

  pendingAudIds(entry: EventSearchEntry): number[] {
    const names = this.pendingAuds().get(entry.id) ?? this.entryAuds(entry)
    return this.allAudiences()
      .filter((a) => names.includes(a.name))
      .map((a) => a.id)
  }

  isAudPendingSelected(entry: EventSearchEntry, aud: Audience): boolean {
    const names = this.pendingAuds().get(entry.id) ?? this.entryAuds(entry)
    return names.includes(aud.name)
  }

  // ── Popover open handlers ─────────────────────────────────────────────────────

  openCategories(entry: EventSearchEntry, popover: PopoverComponent, origin: HTMLElement) {
    this.activePopover = popover
    popover.open(origin)
    this.pendingCats.update((m) => new Map(m).set(entry.id, [...this.entryCats(entry)]))
  }

  openAudiences(entry: EventSearchEntry, popover: PopoverComponent, origin: HTMLElement) {
    this.activePopover = popover
    popover.open(origin)
    this.pendingAuds.update((m) => new Map(m).set(entry.id, [...this.entryAuds(entry)]))
  }

  // ── Picker toggle (no backend call) ───────────────────────────────────────

  togglePendingCategory(entry: EventSearchEntry, catId: number) {
    const cat = this.allCategories().find((c) => c.id === catId)
    if (!cat) return
    const current = this.pendingCats().get(entry.id) ?? this.entryCats(entry)
    const isSelected = current.includes(cat.name)
    if (isSelected && current.length === 1) return
    const newNames = isSelected ? current.filter((n) => n !== cat.name) : [...current, cat.name]
    this.pendingCats.update((m) => new Map(m).set(entry.id, newNames))
  }

  togglePendingAudience(entry: EventSearchEntry, audId: number) {
    const aud = this.allAudiences().find((a) => a.id === audId)
    if (!aud) return
    const current = this.pendingAuds().get(entry.id) ?? this.entryAuds(entry)
    const newNames = current.includes(aud.name) ? current.filter((n) => n !== aud.name) : [...current, aud.name]
    this.pendingAuds.update((m) => new Map(m).set(entry.id, newNames))
  }

  // ── Save (single backend call per picker) ─────────────────────────────────

  savePendingCats(entry: EventSearchEntry) {
    if (this.savingCat()) return
    const names = this.pendingCats().get(entry.id) ?? this.entryCats(entry)
    const newIds = this.allCategories()
      .filter((c) => names.includes(c.name))
      .map((c) => c.id)
    this.savingCat.set(true)
    this.eventService.setCategories(entry.id, newIds).subscribe({
      next: () => {
        this.localCats.update((m) => new Map(m).set(entry.id, names))
        this.savingCat.set(false)
        this.activePopover?.close()
      },
      error: () => {
        this.savingCat.set(false)
        this.translate.get('event.message.update.failed').subscribe((msg) => this.toast.error(msg))
      }
    })
  }

  savePendingAuds(entry: EventSearchEntry) {
    if (this.savingAud()) return
    const names = this.pendingAuds().get(entry.id) ?? this.entryAuds(entry)
    const newIds = this.allAudiences()
      .filter((a) => names.includes(a.name))
      .map((a) => a.id)
    this.savingAud.set(true)
    this.eventService.setAudiences(entry.id, newIds).subscribe({
      next: () => {
        this.localAuds.update((m) => new Map(m).set(entry.id, names))
        this.savingAud.set(false)
        this.activePopover?.close()
      },
      error: () => {
        this.savingAud.set(false)
        this.translate.get('event.message.update.failed').subscribe((msg) => this.toast.error(msg))
      }
    })
  }

  private getTickets(entry: EventSearchEntry) {
    if (this.navView() !== 'regs' || entry.ownTickets === 0) return undefined
    return { count: entry.ownTickets, link: `/event/tickets/${entry.id}` }
  }

  private getParticipation(entry: EventSearchEntry) {
    if (this.navView() !== 'regs' || !entry.ownParticipation) return {}
    return { participation: entry.ownParticipation.status, cancelable: entry.ownTickets === 0 && DateTime.fromISO(entry.start) > DateTime.now() }
  }

  cancelParticipation(value: EventBoardEntry) {
    const entry = this.entries().find((e) => String(e.id) === value.id)
    const registrationId = entry?.ownParticipation?.registrationId
    if (!entry || !registrationId || this.cancelling()) return
    const event = { title: entry.title, start: entry.start, finish: entry.finish, category: entry.categories[0] }
    this.dialog
      .open(RegistrationCancelDialogComponent, { width: '480px', data: { withMessage: true, event } })
      .afterClosed()
      .subscribe((request) => {
        if (request instanceof ParticipantCancelRequest) this.requestCancel(entry.id, registrationId, request)
      })
  }

  private requestCancel(eventId: number, registrationId: number, request: ParticipantCancelRequest) {
    this.cancelling.set(true)
    this.registrationService.cancelParticipant(registrationId, request).subscribe({
      next: () => {
        this.cancelling.set(false)
        this.localCancelled.update((s) => new Set(s).add(eventId))
        this.translate.get('registration.message.declined').subscribe((msg) => this.toast.success(msg))
      },
      error: () => {
        this.cancelling.set(false)
        this.translate.get('registration.message.failed').subscribe((msg) => this.toast.error(msg))
      }
    })
  }

  // ── Misc helpers ───────────────────────────────────────────────────────────

  fillPct(entry: EventSearchEntry): number {
    if (!entry.maxGuestAmount) return 0
    return Math.round((entry.amountAccepted / entry.maxGuestAmount) * 100)
  }

  isReadOnly(entry: EventSearchEntry): boolean {
    return entry.status === 'ENDED' || entry.status === 'CANCELED'
  }

  edit(entry: EventSearchEntry) {
    this.dialog.open(EventEditDialogComponent, { data: { id: entry.id }, width: '760px', maxWidth: '95vw', disableClose: true })
  }

  openTextEdit(entry: EventSearchEntry) {
    this.dialog.open(EventTextEditDialogComponent, { data: { id: entry.id }, width: '480px', maxWidth: '95vw', disableClose: true })
  }

  openBroadcast(entry: EventSearchEntry) {
    this.bottomSheet.open(EventBroadcastSheetComponent, { data: { eventId: entry.id, eventTitle: entry.title, participantCount: entry.amountAccepted } })
  }

  openShare(entry: EventSearchEntry) {
    EventShareLauncher.open(this.dialog, this.bottomSheet, this.breakpointObserver, { eventId: entry.id, eventTitle: entry.title })
  }

  openCancel(entry: EventSearchEntry) {
    this.dialog.open(EventCancelDialogComponent, { width: '480px', data: { event: entry, category: entry.categories[0] } })
  }

  toggleBookmark(entry: EventBoardEntry) {
    const id = +entry.id
    const bookmarked = !entry.bookmarked
    const request = bookmarked ? this.eventService.setBookmarked(id) : this.eventService.clearBookmarked(id)
    request.subscribe({
      next: () => {
        this.localBookmarks.update((m) => new Map(m).set(id, bookmarked))
        this.translate.get(bookmarked ? 'event.message.bookmark.added' : 'event.message.bookmark.removed').subscribe((msg) => this.toast.success(msg))
        if (this.navView() === 'saved') this.refresh.emit()
      },
      error: () => this.translate.get('event.message.update.failed').subscribe((msg) => this.toast.error(msg))
    })
  }

  publish(entry: EventSearchEntry) {
    this.publishing.set(true)
    this.eventService.publish(entry.id).subscribe({
      next: () => {
        this.translate.get('event.message.published').subscribe((msg) => this.toast.success(msg))
        this.publishing.set(false)
        this.refresh.emit()
      },
      error: () => {
        this.translate.get('event.message.update.failed').subscribe((msg) => this.toast.error(msg))
        this.publishing.set(false)
      }
    })
  }

  openCopy(entry: EventSearchEntry) {
    this.router.navigate(['/event/copy', entry.id])
  }

  openDelete(entry: EventSearchEntry) {
    this.dialog
      .open(EventDeleteDialogComponent, { width: '480px', data: { title: entry.title, start: entry.start, finish: entry.finish, category: entry.categories[0] } })
      .afterClosed()
      .subscribe((confirmed) => {
        if (!confirmed) return
        this.eventService.deleteEvent(entry.id).subscribe({
          next: () => {
            this.translate.get('event.message.delete.succeed').subscribe((msg) => this.toast.success(msg))
            this.refresh.emit()
          },
          error: () => this.translate.get('event.message.delete.failed').subscribe((msg) => this.toast.error(msg))
        })
      })
  }
}
