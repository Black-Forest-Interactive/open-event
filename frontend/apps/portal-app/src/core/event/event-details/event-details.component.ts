import { Component, computed, DestroyRef, inject, resource, signal, viewChild, ChangeDetectionStrategy } from '@angular/core'
import { ActivatedRoute, Router } from '@angular/router'
import { Location } from '@angular/common'
import { MatDialog } from '@angular/material/dialog'
import { MatBottomSheet } from '@angular/material/bottom-sheet'
import { BreakpointObserver } from '@angular/cdk/layout'
import { HotToastService } from '@ngxpert/hot-toast'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { EventDetailsInfoComponent } from '../event-details-info/event-details-info.component'
import { EventDetailsLocationComponent } from '../event-details-location/event-details-location.component'
import { EventHostBlockComponent } from '../event-host-block/event-host-block.component'
import { EventGuestListComponent } from '../event-guest-list/event-guest-list.component'
import { EventParticipantsStackComponent } from '../event-participants-stack/event-participants-stack.component'
import { EventBookbarComponent } from '../event-bookbar/event-bookbar.component'
import { RegistrationDetailsComponent } from '../../registration/registration-details/registration-details.component'
import { RegistrationParticipateSheetComponent } from '../../registration/registration-participate-sheet/registration-participate-sheet.component'
import { RegistrationCancelDialogComponent } from '../../registration/registration-cancel-dialog/registration-cancel-dialog.component'
import { EventShareLauncher } from '../../share/event-share-launcher'
import { EventBroadcastSheetComponent } from '../../announcement/event-broadcast-sheet/event-broadcast-sheet.component'
import { EventAnnouncementsComponent } from '../../announcement/event-announcements/event-announcements.component'
import { EventCancelDialogComponent } from '../event-cancel-dialog/event-cancel-dialog.component'
import { EventDeleteDialogComponent } from '../event-delete-dialog/event-delete-dialog.component'
import { EventDialogData } from '../event-dialog-data'
import { EventNavigationService } from '../event-navigation.service'
import { isTicketCancelable } from '../event-tickets/event-tickets.util'
import { EventService, RegistrationService } from '@open-event/portal'
import { AuthService, LoadingBarComponent, toPromise, TourService } from '@open-event/shared'
import { eventDetailsTour } from './event-details.tour'
import { EventInfo, ParticipantCancelRequest, ParticipateRequest, ParticipateResponse } from '@open-event/core'
import { EventDetailsBannerComponent } from '../event-details-banner/event-details-banner.component'
import { ShareSettingsComponent } from '../../share/share-settings/share-settings.component'
import { toSignal } from '@angular/core/rxjs-interop'
import { map } from 'rxjs/operators'

@Component({
  selector: 'portal-event-details',
  templateUrl: './event-details.component.html',
  styleUrls: ['./event-details.component.scss'],
  imports: [
    EventDetailsInfoComponent,
    EventDetailsLocationComponent,
    EventHostBlockComponent,
    EventGuestListComponent,
    EventParticipantsStackComponent,
    EventBookbarComponent,
    RegistrationDetailsComponent,
    LoadingBarComponent,
    EventDetailsBannerComponent,
    ShareSettingsComponent,
    EventAnnouncementsComponent,
    TranslatePipe
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventDetailsComponent {
  readonly registration = computed(() => this.info()?.registration)
  readonly canEdit = computed(() => this.info()?.canEdit ?? false)
  readonly readOnly = computed(() => {
    const status = this.info()?.event.status
    return status === 'ENDED' || status === 'CANCELED'
  })
  readonly location = computed(() => this.info()?.location)
  readonly registrationReloading = signal(false)
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private locationService = inject(Location)
  private service = inject(EventService)
  private registrationService = inject(RegistrationService)
  private dialog = inject(MatDialog)
  private bottomSheet = inject(MatBottomSheet)
  private breakpointObserver = inject(BreakpointObserver)
  private hotToast = inject(HotToastService)
  private translation = inject(TranslateService)
  private authService = inject(AuthService)
  private eventId = toSignal(
    this.route.paramMap.pipe(
      map((p) => {
        const id = p.get('id')
        return id ? +id : undefined
      })
    )
  )
  private infoResource = resource({
    params: this.eventId,
    loader: (p) => (p.params ? toPromise(this.service.getEventInfo(p.params), p.abortSignal) : Promise.resolve(undefined))
  })
  readonly info = computed(() => this.infoResource.value())
  readonly reloading = this.infoResource.isLoading
  readonly longText = computed(() => this.info()?.event.longText ?? '')
  readonly isBookmarked = computed(() => this.info()?.bookmarked ?? false)
  readonly userParticipant = computed(() => {
    const email = this.authService.getPrincipal()?.email.toLowerCase()
    return this.registration()?.participants.find((p) => p.author.email.toLowerCase() === email)
  })
  readonly canParticipate = computed(() => !!this.registration() && !this.canEdit() && !this.readOnly() && !this.userParticipant())
  readonly canViewAnnouncements = computed(() => this.canEdit() || !!this.userParticipant())
  private contactParams = computed(() => (this.canViewAnnouncements() ? this.eventId() : undefined))
  private contactResource = resource({
    params: this.contactParams,
    loader: (p) => toPromise(this.service.getEventContact(p.params), p.abortSignal)
  })
  readonly contact = computed(() => this.contactResource.value())
  readonly ticketSettings = computed(() => {
    const info = this.registration()
    return info?.registration.ticketsEnabled ? (info.ticketSettings ?? undefined) : undefined
  })
  readonly cancelable = computed(() => {
    const info = this.info()
    const settings = this.ticketSettings()
    return !info || !settings || !!this.userParticipant()?.waitingList || isTicketCancelable(info.event, settings)
  })
  private announcementsCard = viewChild(EventAnnouncementsComponent)
  private tourService = inject(TourService)
  private destroyRef = inject(DestroyRef)

  constructor() {
    this.tourService.register(eventDetailsTour, () => !this.reloading())
    this.destroyRef.onDestroy(() => this.tourService.unregister(eventDetailsTour.id))
  }

  reload() {
    this.infoResource.reload()
  }

  goBack() {
    this.locationService.back()
  }

  shareEvent() {
    const info = this.info()
    if (!info) return
    EventShareLauncher.open(this.dialog, this.bottomSheet, this.breakpointObserver, { eventId: info.event.id, eventTitle: info.event.title })
  }

  publishEvent() {
    const id = this.eventId()
    if (!id) return
    this.service.publish(id).subscribe(() => this.reload())
  }

  openBroadcast() {
    const info = this.info()
    if (!info) return
    this.bottomSheet.open(EventBroadcastSheetComponent, {
      data: {
        eventId: info.event.id,
        eventTitle: info.event.title,
        participantCount: info.registration?.participants.length ?? 0,
        onSent: () => this.announcementsCard()?.reload()
      }
    })
  }

  copyEvent() {
    const id = this.eventId()
    if (id) EventNavigationService.navigateToEventCopy(this.router, id)
  }

  openAdmin() {
    const id = this.eventId()
    if (id) EventNavigationService.navigateToEventAdministration(this.router, id)
  }

  cancelEvent() {
    const info = this.info()
    if (!info) return
    this.dialog.open(EventCancelDialogComponent, {
      width: '480px',
      data: { event: info.event, category: info.categories[0]?.name }
    })
  }

  deleteEvent() {
    const info = this.info()
    if (!info) return
    this.dialog
      .open(EventDeleteDialogComponent, { width: '480px', data: this.dialogData(info) })
      .afterClosed()
      .subscribe((result) => {
        if (result) this.service.deleteEvent(info.event.id).subscribe(() => EventNavigationService.navigateToEventShow(this.router))
      })
  }

  toggleBookmark() {
    const id = this.eventId()
    if (!id) return
    const obs = this.isBookmarked() ? this.service.clearBookmarked(id) : this.service.setBookmarked(id)
    obs.subscribe({ next: (info) => this.infoResource.set(info) })
  }

  onSharingChanged(enabled: boolean) {
    const id = this.eventId()
    if (!id) return
    this.service.setShared(id, enabled).subscribe((info) => this.infoResource.set(info))
  }

  participateSelf() {
    if (this.registrationReloading()) return
    const info = this.info()
    const registration = this.registration()
    if (!info || !registration) return
    if (registration.registration.ticketsEnabled) return EventNavigationService.navigateToEventBooking(this.router, info.event.id)
    const sheetRef = this.bottomSheet.open(RegistrationParticipateSheetComponent, {
      data: {
        info,
        titleKey: 'registration.dialog.accept.title',
        submit: (request: ParticipateRequest) => this.registrationService.addParticipant(registration.registration.id, request)
      }
    })
    sheetRef.afterDismissed().subscribe((response) => {
      if (response) this.handleParticipateResponse(response)
    })
  }

  editSelf() {
    if (this.registrationReloading()) return
    const info = this.info()
    const registration = this.registration()
    if (!info || !registration) return
    const sheetRef = this.bottomSheet.open(RegistrationParticipateSheetComponent, {
      data: {
        info,
        participant: this.userParticipant(),
        titleKey: 'registration.dialog.edit.title',
        waitingListAllowed: this.ticketSettings()?.waitingList,
        minPersons: this.cancelable() ? 1 : this.userParticipant()?.size,
        submit: (request: ParticipateRequest) => this.registrationService.changeParticipant(registration.registration.id, request)
      }
    })
    sheetRef.afterDismissed().subscribe((response) => {
      if (response) this.handleParticipateResponse(response)
    })
  }

  cancelSelf() {
    if (this.registrationReloading()) return
    const info = this.info()
    const dialogRef = this.dialog.open(RegistrationCancelDialogComponent, { width: '480px', data: { withMessage: true, event: info ? this.dialogData(info) : undefined } })
    dialogRef.afterClosed().subscribe((request) => {
      if (request instanceof ParticipantCancelRequest) this.requestCancelSelf(request)
    })
  }

  private dialogData(info: EventInfo): EventDialogData {
    return { title: info.event.title, start: info.event.start, finish: info.event.finish, category: info.categories[0]?.name }
  }

  private requestCancelSelf(request: ParticipantCancelRequest) {
    const registration = this.registration()
    if (this.registrationReloading() || !registration) return
    this.registrationReloading.set(true)
    this.registrationService.cancelParticipant(registration.registration.id, request).subscribe({
      next: (r) => this.handleParticipateResponse(r),
      error: () => {
        this.translation.get('registration.message.failed').subscribe((msg) => this.hotToast.error(msg))
        this.registrationReloading.set(false)
      }
    })
  }

  private handleParticipateResponse(response: ParticipateResponse) {
    const current = this.info()
    if (current && current.registration) {
      this.infoResource.set({ ...current, registration: { ...current.registration, participants: response.participants } })
    }
    switch (response.status) {
      case 'ACCEPTED':
        this.translation.get('registration.message.accepted').subscribe((msg) => this.hotToast.success(msg))
        break
      case 'WAITING_LIST_DECREASE_SIZE':
      case 'WAITING_LIST':
        this.translation.get('registration.message.waiting').subscribe((msg) => this.hotToast.info(msg))
        break
      case 'DECLINED':
        this.translation.get('registration.message.declined').subscribe((msg) => this.hotToast.warning(msg))
        break
      case 'FAILED':
        this.translation.get('registration.message.failed').subscribe((msg) => this.hotToast.error(msg))
        break
    }
    this.registrationReloading.set(false)
  }
}
