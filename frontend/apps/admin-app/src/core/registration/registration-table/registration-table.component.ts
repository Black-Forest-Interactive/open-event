import { ChangeDetectionStrategy, Component, computed, inject, input, output, resource } from '@angular/core'
import { DatePipe } from '@angular/common'
import { MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatMenuModule } from '@angular/material/menu'
import { MatTableModule } from '@angular/material/table'
import { TranslatePipe } from '@ngx-translate/core'
import { RegistrationService } from '@open-event/admin'
import { ParticipantDetails, ParticipateResponse, RegistrationInfo } from '@open-event/core'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe } from '@open-event/ui'
import { ConfirmService } from '../../../shared/confirm.service'

@Component({
  selector: 'admin-registration-table',
  templateUrl: './registration-table.component.html',
  imports: [DatePipe, MatIconButton, MatIcon, MatMenuModule, MatTableModule, TranslatePipe, LoadingBarComponent, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RegistrationTableComponent {
  private service = inject(RegistrationService)
  private confirm = inject(ConfirmService)

  readonly data = input.required<RegistrationInfo>()
  readonly editEvent = output<ParticipantDetails>()
  readonly changeResponse = output<ParticipateResponse>()

  private registrationResource = resource({
    params: () => this.data(),
    loader: ({ params, abortSignal }) => toPromise(this.service.getRegistrationDetails(params.registration.id), abortSignal)
  })
  readonly participants = computed(() => (this.registrationResource.hasValue() ? this.registrationResource.value().participants : []))
  readonly loading = this.registrationResource.isLoading
  readonly failed = computed(() => !!this.registrationResource.error())

  displayedColumns: string[] = ['rank', 'person', 'size', 'status', 'timestamp', 'cmd']

  getContacts(participant: ParticipantDetails): string[] {
    const { email, phone, mobile } = participant.author
    return [...new Set([email, phone, mobile])].filter((value) => !!value)
  }

  remove(participant: ParticipantDetails) {
    const { firstName, lastName, name } = participant.author
    const details = [firstName && lastName ? `${firstName} ${lastName}` : name]
    this.confirm
      .run({ title: 'registration.dialog.cancel.title', text: 'registration.dialog.cancel.question', details }, () => this.service.removeParticipant(this.data().registration.id, participant.id))
      .subscribe((response) => this.changeResponse.emit(response))
  }
}
