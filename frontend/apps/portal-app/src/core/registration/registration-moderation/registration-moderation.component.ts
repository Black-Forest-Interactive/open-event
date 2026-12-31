import { Component, computed, inject, input, resource, signal, ChangeDetectionStrategy } from '@angular/core'
import { RegistrationEditDialogComponent } from '../registration-edit-dialog/registration-edit-dialog.component'
import { RegistrationCancelDialogComponent } from '../registration-cancel-dialog/registration-cancel-dialog.component'
import { AuthService, LoadingBarComponent, toPromise } from '@open-event/shared'
import { MatDialog } from '@angular/material/dialog'
import { HotToastService } from '@ngxpert/hot-toast'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { RegistrationParticipateManualDialogComponent } from '../registration-participate-manual-dialog/registration-participate-manual-dialog.component'
import { Participant, ParticipantAddRequest, ParticipantCancelRequest, ParticipantTrust, ParticipateRequest, ParticipateResponse, RegistrationInfo } from '@open-event/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { DatePipe } from '@angular/common'
import { MatIcon } from '@angular/material/icon'
import { MatTooltip } from '@angular/material/tooltip'
import { Roles } from '../../../shared/roles'
import { RegistrationService } from '@open-event/portal'
import { AvatarComponent } from '@open-event/ui'

@Component({
  selector: 'portal-registration-moderation',
  templateUrl: './registration-moderation.component.html',
  styleUrl: './registration-moderation.component.scss',
  imports: [MatIcon, MatIconButton, MatTooltip, TranslatePipe, DatePipe, AvatarComponent, MatButton, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RegistrationModerationComponent {
  data = input<RegistrationInfo | undefined>()
  private service = inject(RegistrationService)
  private dialog = inject(MatDialog)
  private hotToast = inject(HotToastService)
  private translation = inject(TranslateService)
  private authService = inject(AuthService)
  readonly adminOrManager = computed(() => this.authService.hasRole(Roles.REGISTRATION_MANAGE, Roles.REGISTRATION_ADMIN))
  private reloading = signal(false)
  private detailsResource = resource({
    params: this.data,
    loader: (p) => (p.params ? toPromise(this.service.getDetails(p.params.registration.id), p.abortSignal) : Promise.resolve(undefined))
  })

  readonly loading = computed(() => this.reloading() || this.detailsResource.isLoading())
  readonly participants = computed(() => this.detailsResource.value()?.participants ?? [])
  private accepted = computed(() => this.participants().filter((p) => !p.waitingList))
  readonly registrations = computed(() => this.accepted().length)
  readonly persons = computed(() => this.accepted().reduce((sum, p) => sum + p.size, 0))
  readonly remaining = computed(() => Math.max(0, (this.data()?.registration.maxGuestAmount ?? 0) - (this.data()?.heldPlaces ?? 0) - this.persons()))

  editParticipant(part: Participant) {
    if (this.loading() || !this.data()) return
    this.dialog
      .open(RegistrationEditDialogComponent, { width: '480px', data: part })
      .afterClosed()
      .subscribe((request) => {
        if (request) this.requestEditParticipant(part, request)
      })
  }

  removeParticipant(part: Participant) {
    if (this.loading() || !this.data()) return
    this.dialog
      .open(RegistrationCancelDialogComponent, { width: '480px', data: { withMessage: false, participant: { name: part.author.name, size: part.size } } })
      .afterClosed()
      .subscribe((request) => {
        if (request instanceof ParticipantCancelRequest) this.requestRemoveParticipant(part, request)
      })
  }

  setTrust(participant: Participant, value: ParticipantTrust) {
    const reg = this.data()
    if (this.loading() || !reg) return
    this.reloading.set(true)
    this.service.setTrust(reg.registration.id, participant.id, value).subscribe({
      next: () => this.finishChange('registration.trust.message.saved', true),
      error: () => this.finishChange('registration.trust.message.failed', false)
    })
  }

  private finishChange(message: string, success: boolean) {
    const text = this.translation.instant(message)
    if (success) this.hotToast.success(text)
    else this.hotToast.error(text)
    this.reloading.set(false)
    this.detailsResource.reload()
  }

  participateManual() {
    if (!this.data() || this.loading()) return
    this.dialog
      .open(RegistrationParticipateManualDialogComponent, { width: '480px' })
      .afterClosed()
      .subscribe((request) => {
        if (request) this.requestParticipateManual(request)
      })
  }

  private requestEditParticipant(participant: Participant, request: ParticipateRequest) {
    const reg = this.data()
    if (this.loading() || !reg) return
    this.reloading.set(true)
    this.service.moderationChangeParticipant(reg.registration.id, participant.id, request).subscribe((r) => this.handleParticipateResponse(r))
  }

  private requestRemoveParticipant(participant: Participant, request: ParticipantCancelRequest) {
    const reg = this.data()
    if (this.loading() || !reg) return
    this.reloading.set(true)
    this.service.moderationRemoveParticipant(reg.registration.id, participant.id, request).subscribe({
      next: () => this.finishChange('registration.message.removed', true),
      error: () => this.finishChange('registration.message.failed', false)
    })
  }

  private requestParticipateManual(request: ParticipantAddRequest) {
    const reg = this.data()
    if (!reg || this.loading()) return
    this.reloading.set(true)
    this.service.moderationParticipateManual(reg.registration.id, request).subscribe((r) => this.handleParticipateResponse(r))
  }

  private handleParticipateResponse(response: ParticipateResponse) {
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
    this.reloading.set(false)
    this.detailsResource.reload()
  }
}
