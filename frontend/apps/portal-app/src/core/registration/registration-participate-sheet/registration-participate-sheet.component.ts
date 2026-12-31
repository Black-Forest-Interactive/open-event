import { Component, computed, inject, signal, ChangeDetectionStrategy } from '@angular/core'
import { MAT_BOTTOM_SHEET_DATA, MatBottomSheetRef } from '@angular/material/bottom-sheet'
import { Observable } from 'rxjs'
import { EventInfo, Participant, ParticipateRequest, ParticipateResponse } from '@open-event/core'
import { downloadIcs } from '@open-event/shared'
import { EventStripComponent, StepperInputComponent } from '@open-event/ui'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { getRemainingPlaces, getTicketLimit, needsWaitingList } from '../registration.util'

export interface RegistrationParticipateSheetData {
  info: EventInfo
  participant?: Participant
  titleKey: string
  waitingListAllowed?: boolean
  minPersons?: number
  submit: (request: ParticipateRequest) => Observable<ParticipateResponse>
}

@Component({
  selector: 'portal-registration-participate-sheet',
  templateUrl: './registration-participate-sheet.component.html',
  styleUrl: './registration-participate-sheet.component.scss',
  imports: [TranslatePipe, MatButton, MatIconButton, MatIcon, MatFormField, MatLabel, MatInput, EventStripComponent, StepperInputComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RegistrationParticipateSheetComponent {
  data = inject<RegistrationParticipateSheetData>(MAT_BOTTOM_SHEET_DATA)

  private translate = inject(TranslateService)
  private toast = inject(HotToastService)
  private bottomSheetRef = inject<MatBottomSheetRef<RegistrationParticipateSheetComponent, ParticipateResponse>>(MatBottomSheetRef)
  private currentSize = this.data.participant?.size ?? 0
  private response = signal<ParticipateResponse | undefined>(undefined)

  readonly step = signal<'form' | 'success'>('form')
  readonly submitting = signal(false)
  readonly persons = signal(Math.max(1, this.currentSize))
  readonly note = signal(this.data.participant?.note ?? '')

  readonly event = computed(() => this.data.info.event)
  readonly remaining = computed(() => getRemainingPlaces(this.data.info.registration, this.data.participant?.id))
  readonly willWaitlist = computed(() => !this.data.info.registration || needsWaitingList(this.data.info.registration, this.persons(), this.data.participant))
  readonly accepted = !!this.data.participant && !this.data.participant.waitingList
  readonly minPersons = this.data.minPersons ?? 1
  readonly blocked = computed(() => this.willWaitlist() && (this.accepted || (this.data.waitingListAllowed === false && !this.data.participant)))
  readonly ticketLimit = computed(() => getTicketLimit(this.data.info.registration))
  readonly maxPersons = computed(() => {
    const capacity = this.data.info.registration?.registration.maxGuestAmount ?? 1
    return Math.max(1, this.currentSize, Math.min(capacity, this.ticketLimit() ?? capacity))
  })

  submit() {
    if (this.submitting() || this.blocked()) return
    this.submitting.set(true)
    this.data.submit(new ParticipateRequest(this.persons(), this.note())).subscribe({
      next: (response) => {
        this.submitting.set(false)
        this.response.set(response)
        this.step.set('success')
      },
      error: () => {
        this.submitting.set(false)
        this.translate.get('registration.message.failed').subscribe((msg) => this.toast.error(msg))
      }
    })
  }

  close() {
    this.bottomSheetRef.dismiss(this.response())
  }

  downloadCalendar() {
    const info = this.data.info
    downloadIcs({ title: info.event.title, longText: info.event.longText, start: info.event.start, finish: info.event.finish, location: info.location })
  }
}
