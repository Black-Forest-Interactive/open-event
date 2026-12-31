import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatCard } from '@angular/material/card'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { EventInfo, ParticipantDetails, ParticipateResponse } from '@open-event/core'
import { RegistrationFormComponent, RegistrationFormMode } from '../../registration/registration-form/registration-form.component'
import { RegistrationTableComponent } from '../../registration/registration-table/registration-table.component'

@Component({
  selector: 'admin-event-details-registration',
  templateUrl: './event-details-registration.component.html',
  imports: [MatButton, MatCard, MatIcon, TranslatePipe, RegistrationFormComponent, RegistrationTableComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventDetailsRegistrationComponent {
  private hotToast = inject(HotToastService)
  private translation = inject(TranslateService)

  event = input.required<EventInfo>()
  changeResponse = output<ParticipateResponse>()
  readonly forms = signal<{ mode: RegistrationFormMode; participant?: ParticipantDetails }[]>([])

  open(mode: RegistrationFormMode, participant?: ParticipantDetails) {
    this.forms.set([{ mode, participant }])
  }

  handleParticipateResponse(response: ParticipateResponse) {
    this.forms.set([])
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
    this.changeResponse.emit(response)
  }
}
