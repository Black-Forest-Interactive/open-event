import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, output, resource, signal } from '@angular/core'
import { FormControl, FormGroup, FormGroupDirective, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDatepickerModule } from '@angular/material/datepicker'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Absence, AbsenceService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { DateTime } from 'luxon'
import { Observable } from 'rxjs'

@Component({
  selector: 'portal-account-absences',
  templateUrl: './account-absences.component.html',
  imports: [DatePipe, ReactiveFormsModule, MatButton, MatIconButton, MatDatepickerModule, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AccountAbsencesComponent {
  private service = inject(AbsenceService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly changed = output<void>()
  readonly closed = output<void>()

  readonly today = DateTime.now().startOf('day')
  readonly saving = signal(false)
  readonly fg = new FormGroup({
    start: new FormControl<DateTime | null>(null, Validators.required),
    finish: new FormControl<DateTime | null>(null),
    note: new FormControl('', { nonNullable: true, validators: Validators.maxLength(255) })
  })

  private absenceResource = resource({ loader: (p) => toPromise(this.service.getUpcoming(), p.abortSignal) })
  readonly absences = computed(() => (this.absenceResource.hasValue() ? this.absenceResource.value() : []))
  readonly loading = this.absenceResource.isLoading
  readonly failed = computed(() => !!this.absenceResource.error())

  save(form: FormGroupDirective) {
    const { start, finish, note } = this.fg.getRawValue()
    if (this.fg.invalid || !start) {
      this.fg.markAllAsTouched()
      return
    }
    const request = { start: start.toFormat('yyyy-MM-dd'), finish: (finish ?? start).toFormat('yyyy-MM-dd'), note: note.trim() }
    this.run(this.service.createAbsence(request), () => form.resetForm())
  }

  remove(absence: Absence) {
    this.run(this.service.deleteAbsence(absence.id))
  }

  private run(action: Observable<Absence>, done?: () => void) {
    if (this.saving()) return
    this.saving.set(true)
    action.subscribe({
      next: () => {
        this.saving.set(false)
        done?.()
        this.absenceResource.reload()
        this.changed.emit()
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }
}
