import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, output, resource, signal } from '@angular/core'
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AppointmentAnswer, KidsAssignmentInfo, KidsGroupInfo, KidsService, KidsServiceInfo } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe } from '@open-event/ui'
import { Observable } from 'rxjs'
import { POLL_ICONS } from '../kids-poll.util'

const ORDER: AppointmentAnswer[] = ['YES', 'MAYBE', 'OPEN', 'NO']

@Component({
  selector: 'portal-kids-assignments',
  templateUrl: './kids-assignments.component.html',
  imports: [ReactiveFormsModule, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatSelectModule, TranslatePipe, LoadingBarComponent, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsAssignmentsComponent {
  private api = inject(KidsService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly group = input.required<KidsGroupInfo>()
  readonly dayId = input.required<number>()
  readonly service = input.required<KidsServiceInfo>()
  readonly changed = output<void>()

  readonly icons = POLL_ICONS
  readonly saving = signal(false)
  readonly open = linkedSignal({ source: computed(() => this.service().appointmentId), computation: () => false })
  readonly fg = new FormGroup({
    responsibilityId: new FormControl<number | null>(null),
    name: new FormControl('', { nonNullable: true, validators: Validators.maxLength(255) }),
    amount: new FormControl(1, { nonNullable: true, validators: [Validators.required, Validators.min(1), Validators.max(99), Validators.pattern(/^\d+$/)] })
  })

  private candidateResource = resource({
    params: () => (this.open() ? { id: this.group().groupId, dayId: this.dayId(), appointmentId: this.service().appointmentId } : undefined),
    loader: (p) => toPromise(this.api.getCandidates(p.params.id, p.params.dayId, p.params.appointmentId), p.abortSignal)
  })
  readonly loading = this.candidateResource.isLoading
  readonly failed = computed(() => !!this.candidateResource.error())
  readonly candidates = computed(() => {
    const assigned = this.service().assignments.map((a) => a.account?.id)
    const candidates = (this.candidateResource.hasValue() ? this.candidateResource.value() : []).filter((c) => !assigned.includes(c.account.id))
    return ORDER.map((answer) => ({ answer, entries: candidates.filter((c) => c.answer === answer) })).filter((g) => g.entries.length > 0)
  })

  addPerson(accountId: number) {
    this.add(accountId, '', 1)
  }

  addName() {
    const { name, amount } = this.fg.getRawValue()
    if (this.fg.invalid || !name.trim()) return
    this.add(null, name.trim(), amount)
  }

  remove(assignment: KidsAssignmentInfo) {
    this.run(this.api.removeAssignment(this.group().groupId, this.dayId(), this.service().appointmentId, assignment.id))
  }

  private add(accountId: number | null, name: string, amount: number) {
    const request = { responsibilityId: this.fg.getRawValue().responsibilityId, accountId, name, amount }
    this.run(this.api.addAssignment(this.group().groupId, this.dayId(), this.service().appointmentId, request))
  }

  private run(action: Observable<KidsServiceInfo>) {
    if (this.saving()) return
    this.saving.set(true)
    action.subscribe({
      next: () => {
        this.saving.set(false)
        this.fg.reset()
        this.changed.emit()
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }
}
