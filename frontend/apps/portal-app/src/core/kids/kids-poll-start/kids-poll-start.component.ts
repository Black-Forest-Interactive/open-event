import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal, untracked } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatDatepickerModule } from '@angular/material/datepicker'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { KidsPollInfo, KidsPollServiceInfo, KidsService } from '@open-event/portal'
import { DateTime } from 'luxon'
import { map } from 'rxjs'
import { getPollPeriod } from '../kids-poll.util'

@Component({
  selector: 'portal-kids-poll-start',
  templateUrl: './kids-poll-start.component.html',
  imports: [ReactiveFormsModule, MatButton, MatDatepickerModule, MatFormFieldModule, MatIcon, MatInput, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsPollStartComponent {
  private service = inject(KidsService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly groupId = input.required<number>()
  readonly services = input.required<KidsPollServiceInfo[]>()
  readonly started = output<KidsPollInfo>()
  readonly canceled = output<void>()

  readonly today = DateTime.now().startOf('day')
  readonly saving = signal(false)
  readonly fg = new FormGroup({
    from: new FormControl<DateTime | null>(null, Validators.required),
    until: new FormControl<DateTime | null>(null, Validators.required),
    respondUntil: new FormControl<DateTime | null>(null, Validators.required)
  })
  private value = toSignal(this.fg.valueChanges.pipe(map(() => this.fg.getRawValue())), { initialValue: this.fg.getRawValue() })
  private selected = computed(() => {
    const { from, until } = this.value()
    if (!from?.isValid || !until?.isValid) return []
    const [start, end] = [from.toFormat('yyyy-MM-dd'), until.toFormat('yyyy-MM-dd')]
    return this.services().filter((s) => s.date >= start && s.date <= end)
  })
  readonly amount = computed(() => this.selected().length)
  readonly firstDate = computed(() => {
    const first = this.selected()[0]
    return first ? DateTime.fromISO(first.date) : null
  })

  constructor() {
    effect(() => {
      const period = getPollPeriod(this.services(), this.today)
      if (period && !untracked(this.value).from) this.fg.setValue(period)
    })
  }

  save() {
    if (this.saving()) return
    const { from, until, respondUntil } = this.fg.getRawValue()
    if (this.fg.invalid || !from || !until || !respondUntil || this.amount() === 0) {
      this.fg.markAllAsTouched()
      this.toast.error(this.translate.instant('group.message.invalid'))
      return
    }
    this.saving.set(true)
    this.service.startPoll(this.groupId(), { from: from.toISODate() ?? '', until: until.toISODate() ?? '', respondUntil: respondUntil.toISODate() ?? '' }).subscribe({
      next: (poll) => {
        this.saving.set(false)
        this.toast.success(this.translate.instant('kids.poll.message.started'))
        this.started.emit(poll)
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }
}
