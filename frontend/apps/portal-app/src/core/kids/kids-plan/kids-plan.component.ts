import { Location } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, untracked } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { FormArray, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDatepickerModule } from '@angular/material/datepicker'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { KidsService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { DateTime } from 'luxon'
import { map } from 'rxjs'
import { KidsServiceFormComponent } from '../kids-service-form/kids-service-form.component'
import { countPlanDays, createServiceForm, getNextSunday, KidsServiceForm, MAX_PLAN_DAYS, toServiceRequest } from '../kids.util'

const DEFAULT_WEEKS = 12
const MAX_SERVICES = 5

@Component({
  selector: 'portal-kids-plan',
  templateUrl: './kids-plan.component.html',
  imports: [ReactiveFormsModule, RouterLink, MatButton, MatIconButton, MatDatepickerModule, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, LoadingBarComponent, KidsServiceFormComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsPlanComponent {
  private service = inject(KidsService)
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly today = DateTime.now().startOf('day')
  readonly maxDays = MAX_PLAN_DAYS
  readonly maxServices = MAX_SERVICES
  readonly saving = signal(false)
  readonly ready = signal(false)
  readonly groupId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { requireSync: true })

  readonly fg = new FormGroup({
    from: new FormControl<DateTime | null>(null, Validators.required),
    until: new FormControl<DateTime | null>(null, Validators.required),
    services: new FormArray<KidsServiceForm>([])
  })
  private value = toSignal(this.fg.valueChanges.pipe(map(() => this.fg.getRawValue())), { initialValue: this.fg.getRawValue() })
  readonly amount = computed(() => countPlanDays(this.value().from, this.value().until))
  readonly weekday = computed(() => (this.value().from?.isValid ? this.value().from?.setLocale(this.translate.currentLang() ?? 'de').weekdayLong : ''))
  readonly sameStart = computed(() => new Set(this.value().services.map((s) => s.start)).size < this.value().services.length)

  private dataResource = resource({
    params: this.groupId,
    loader: async (p) => {
      const group = await toPromise(this.service.getGroup(p.params), p.abortSignal)
      return { group, days: group.canManage ? await toPromise(this.service.getDays(p.params, this.today.toISODate() ?? ''), p.abortSignal) : [] }
    }
  })
  readonly data = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))
  readonly loading = this.dataResource.isLoading

  constructor() {
    effect(() => {
      const data = this.data()
      if (!data?.group.canManage || untracked(this.ready)) return
      const last = data.days.at(-1)
      const from = last ? DateTime.fromISO(last.date).plus({ weeks: 1 }) : getNextSunday(this.today)
      const services = (last?.services ?? []).filter((s) => s.status === 'ACTIVE').map((s) => createServiceForm(toServiceRequest(s)))
      ;(services.length > 0 ? services : [createServiceForm()]).forEach((s) => this.fg.controls.services.push(s))
      this.fg.patchValue({ from, until: from.plus({ weeks: DEFAULT_WEEKS }) })
      this.ready.set(true)
    })
  }

  goBack() {
    this.location.back()
  }

  addService() {
    this.fg.controls.services.push(createServiceForm({ start: '', finish: '', needed: 2 }))
  }

  save() {
    if (this.saving()) return
    const { from, until, services } = this.fg.getRawValue()
    if (this.fg.invalid || !from || !until || this.sameStart() || this.amount() === 0 || this.amount() > MAX_PLAN_DAYS) {
      this.fg.markAllAsTouched()
      this.toast.error(this.translate.instant('group.message.invalid'))
      return
    }
    this.saving.set(true)
    this.service.planDays(this.groupId(), { from: from.toISODate() ?? '', until: until.toISODate() ?? '', services }).subscribe({
      next: (days) => {
        this.toast.success(this.translate.instant(days.length === 1 ? 'kids.message.plannedOne' : 'kids.message.planned', { count: days.length }))
        this.router.navigate(['/kids/details', this.groupId()], { replaceUrl: true }).then()
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('kids.message.planFailed'))
      }
    })
  }
}
