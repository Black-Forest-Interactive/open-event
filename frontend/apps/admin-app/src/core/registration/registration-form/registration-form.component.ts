import { ChangeDetectionStrategy, Component, computed, inject, input, OnInit, output, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { RegistrationService } from '@open-event/admin'
import { AccountSearchEntry, ParticipantDetails, ParticipateRequest, ParticipateResponse } from '@open-event/core'
import { atLeastOneRequiredValidator } from '@open-event/shared'
import { AccountDisplayNamePipe } from '@open-event/ui'
import { AccountSelectComponent } from '../../account/account-select/account-select.component'

export type RegistrationFormMode = 'account' | 'manual' | 'edit'

@Component({
  selector: 'admin-registration-form',
  templateUrl: './registration-form.component.html',
  imports: [ReactiveFormsModule, MatButton, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, AccountDisplayNamePipe, AccountSelectComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RegistrationFormComponent implements OnInit {
  private service = inject(RegistrationService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private fb = inject(FormBuilder).nonNullable

  readonly registrationId = input.required<number>()
  readonly mode = input.required<RegistrationFormMode>()
  readonly participant = input<ParticipantDetails>()
  readonly saved = output<ParticipateResponse>()
  readonly closed = output<void>()

  readonly account = signal<AccountSearchEntry | undefined>(undefined)
  readonly processing = signal(false)
  readonly title = computed(() => `registration.dialog.${this.mode()}.title`)
  readonly fg = this.fb.group(
    {
      firstName: ['', Validators.required],
      lastName: ['', Validators.required],
      email: ['', Validators.email],
      phone: [''],
      mobile: [''],
      size: [1, [Validators.required, Validators.min(1)]],
      note: ['']
    },
    { validators: [atLeastOneRequiredValidator(['email', 'phone', 'mobile'])] }
  )

  ngOnInit() {
    const participant = this.participant()
    if (participant) this.fg.patchValue({ size: participant.size, note: participant.note })
  }

  valid(): boolean {
    if (this.mode() === 'manual') return this.fg.valid
    return this.fg.controls.size.valid && (this.mode() === 'edit' || !!this.account())
  }

  save() {
    if (!this.valid() || this.processing()) return
    this.processing.set(true)
    this.getAction().subscribe({
      next: (response) => this.saved.emit(response),
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('action.failed'))
      }
    })
  }

  private getAction() {
    const id = this.registrationId()
    const value = this.fg.getRawValue()
    const request = new ParticipateRequest(value.size, value.note)
    const participant = this.participant()
    const account = this.account()
    if (participant) return this.service.changeParticipant(id, participant.id, request)
    if (this.mode() === 'account' && account) return this.service.addParticipantAccount(id, account.id, request)
    return this.service.addParticipantManual(id, value)
  }
}
