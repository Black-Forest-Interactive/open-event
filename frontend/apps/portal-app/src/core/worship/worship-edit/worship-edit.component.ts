import { DatePipe, Location } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, untracked } from '@angular/core'
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop'
import { AbstractControl, FormArray, FormBuilder, FormControl, FormGroup, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms'
import { MatAutocompleteModule } from '@angular/material/autocomplete'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDatepickerModule } from '@angular/material/datepicker'
import { MatDialog } from '@angular/material/dialog'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { WorshipChangeRequest, WorshipInfo, WorshipPersonInfo, WorshipService } from '@open-event/portal'
import { ConfirmDialogComponent, LoadingBarComponent, toPromise } from '@open-event/shared'
import { DateTime } from 'luxon'
import { filterPersonOptions, getCopyDate, getNextSunday, getPersonName, PAST_DAYS, PersonOption, PersonValue, toPersonOptions, toPersonRequest, toPersonValue } from '../worship.util'

const MAX_PEOPLE = 30
const TASKS = ['host', 'band', 'sermon']

type PersonForm = FormGroup<{ id: FormControl<number | null>; task: FormControl<string>; person: FormControl<PersonValue> }>

@Component({
  selector: 'portal-worship-edit',
  templateUrl: './worship-edit.component.html',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatAutocompleteModule,
    MatButton,
    MatIconButton,
    MatDatepickerModule,
    MatFormFieldModule,
    MatIcon,
    MatInput,
    MatSelectModule,
    TranslatePipe,
    LoadingBarComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class WorshipEditComponent {
  private service = inject(WorshipService)
  private fb = inject(FormBuilder).nonNullable
  private router = inject(Router)
  private location = inject(Location)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private snapshot = inject(ActivatedRoute).snapshot

  readonly id = Number(this.snapshot.paramMap.get('id')) || undefined
  private copyId = Number(this.snapshot.queryParamMap.get('copy')) || null
  private today = DateTime.now().startOf('day')

  readonly maxPeople = MAX_PEOPLE
  readonly getPersonName = getPersonName
  readonly saving = signal(false)
  readonly ready = signal(false)
  private template = signal<WorshipInfo | undefined>(undefined)

  readonly fg = this.fb.group({
    siteId: new FormControl<number | null>(null, Validators.required),
    copyFrom: new FormControl<number | null>(null),
    title: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    date: new FormControl<DateTime | null>(getNextSunday(this.today), Validators.required),
    startTime: ['10:00', Validators.required],
    theme: ['', Validators.maxLength(255)],
    special: ['', Validators.maxLength(255)],
    offering: ['', Validators.maxLength(255)],
    people: new FormArray<PersonForm>([])
  })
  private siteId = toSignal(this.fg.controls.siteId.valueChanges, { initialValue: null })

  private dataResource = resource({
    loader: (p) => this.load(p.abortSignal)
  })
  readonly data = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))
  readonly loading = this.dataResource.isLoading
  readonly templates = computed(() => (this.data()?.services ?? []).filter((s) => s.siteId === this.siteId()))
  private accountResource = resource({
    params: () => this.siteId() ?? undefined,
    loader: (p) => toPromise(this.service.getAccounts(p.params), p.abortSignal)
  })
  private options = computed(() => toPersonOptions(this.accountResource.hasValue() ? this.accountResource.value() : []))

  constructor() {
    effect(() => {
      const data = this.data()
      if (!data || untracked(this.ready)) return
      untracked(() => this.fillForm(data.worship, data.sites[0]?.id))
    })
    this.fg.controls.copyFrom.valueChanges.pipe(takeUntilDestroyed()).subscribe((id) => this.loadTemplate(id))
    this.fg.controls.date.valueChanges.pipe(takeUntilDestroyed()).subscribe(() => this.applyTemplate())
  }

  goBack() {
    this.location.back()
  }

  getOptions(person: PersonForm): PersonOption[] {
    return filterPersonOptions(this.options(), person.controls.person.value)
  }

  isLinked(person: PersonForm): boolean {
    return typeof person.controls.person.value !== 'string'
  }

  addPerson() {
    this.fg.controls.people.push(this.createPerson('', ''))
    this.fg.controls.people.markAsDirty()
  }

  removePerson(index: number) {
    this.fg.controls.people.removeAt(index)
    this.fg.controls.people.markAsDirty()
  }

  selectSite() {
    this.fg.controls.copyFrom.setValue(null)
    this.fg.controls.people.controls.forEach((p) => p.controls.person.setValue(getPersonName(p.controls.person.value)))
  }

  save() {
    if (this.saving()) return
    this.removeEmptyPeople()
    const { siteId, date } = this.fg.getRawValue()
    if (this.fg.invalid || !siteId || !date?.isValid) {
      this.fg.markAllAsTouched()
      this.toast.error(this.translate.instant('group.message.invalid'))
      return
    }
    const request = this.toRequest(date)
    const id = this.id
    this.saving.set(true)
    const save$ = id ? this.service.updateService(id, request) : this.service.createService(siteId, request)
    save$.subscribe({
      next: (worship) => {
        this.toast.success(this.translate.instant(id ? 'worship.message.saved' : 'worship.message.created'))
        if (id) this.goBack()
        else this.router.navigate(['/service', worship.id], { replaceUrl: true }).then()
      },
      error: () => this.showError('worship.message.saveFailed')
    })
  }

  cancel(id: number) {
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'worship.cancel.title', text: 'worship.cancel.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (!result || this.saving()) return
        this.saving.set(true)
        this.service.cancelService(id).subscribe({
          next: () => {
            this.toast.success(this.translate.instant('worship.message.canceled'))
            this.goBack()
          },
          error: () => this.showError('action.error')
        })
      })
  }

  private async load(signal: AbortSignal) {
    const [sites, worship, services] = await Promise.all([
      toPromise(this.service.getSites(), signal),
      this.id ? toPromise(this.service.getService(this.id), signal) : undefined,
      this.id ? [] : toPromise(this.service.getServices(this.today.minus({ days: PAST_DAYS }).toISODate() ?? ''), signal)
    ])
    return { sites: sites.filter((s) => s.canManage), worship, services: services.filter((s) => s.canManage && s.items > 0).reverse() }
  }

  private fillForm(worship: WorshipInfo | undefined, siteId: number | undefined) {
    if (this.id ? !worship?.canManage : !siteId) return
    if (worship) {
      const { title, theme, special, offering } = worship
      const start = DateTime.fromISO(worship.start)
      this.fg.patchValue({ siteId: worship.siteId, title, theme, special, offering, date: start.startOf('day'), startTime: start.toFormat('HH:mm') })
      this.setPeople(worship.people.map((p) => this.createPerson(p.task, toPersonValue(p), p.id)))
    } else {
      const copy = this.data()?.services.find((s) => s.id === this.copyId)
      this.fg.patchValue({ siteId: copy?.siteId ?? siteId, title: this.translate.instant('worship.defaultTitle') })
      this.setPeople(TASKS.map((task) => this.createPerson(this.translate.instant('worship.task.' + task), '')))
      if (copy) this.fg.patchValue({ date: getCopyDate(copy.start, this.today), copyFrom: copy.id })
    }
    this.ready.set(true)
  }

  private loadTemplate(id: number | null) {
    this.template.set(undefined)
    if (!id) return
    this.service.getService(id).subscribe({
      next: (template) => {
        if (this.fg.controls.copyFrom.value !== id) return
        this.template.set(template)
        const { title, startTime } = this.fg.controls
        if (title.pristine) title.setValue(template.title)
        if (startTime.pristine) startTime.setValue(DateTime.fromISO(template.start).toFormat('HH:mm'))
        this.applyTemplate()
      },
      error: () => this.showError('worship.message.templateFailed')
    })
  }

  private applyTemplate() {
    const template = this.template()
    if (!template) return
    const { date, theme, special, offering, people } = this.fg.controls
    const sameDay = date.value?.toISODate() === template.start.slice(0, 10)
    if (theme.pristine) theme.setValue(sameDay ? template.theme : '')
    if (special.pristine) special.setValue(sameDay ? template.special : '')
    if (offering.pristine) offering.setValue(sameDay ? template.offering : '')
    if (people.pristine) this.setPeople(template.people.map((p: WorshipPersonInfo) => this.createPerson(p.task, sameDay ? toPersonValue(p) : '')))
  }

  private removeEmptyPeople() {
    const { people } = this.fg.controls
    const filled = people.controls.filter((p) => p.controls.task.value.trim() || getPersonName(p.controls.person.value).trim())
    if (filled.length < people.length) this.setPeople(filled)
  }

  private setPeople(people: PersonForm[]) {
    this.fg.controls.people.clear()
    people.forEach((p) => this.fg.controls.people.push(p))
  }

  private createPerson(task: string, person: PersonValue, id: number | null = null): PersonForm {
    return this.fb.group({
      id: new FormControl<number | null>(id),
      task: [task, [notBlank, Validators.maxLength(255)]],
      person: this.fb.control<PersonValue>(person)
    })
  }

  private toRequest(date: DateTime): WorshipChangeRequest {
    const value = this.fg.getRawValue()
    return {
      title: value.title.trim(),
      start: `${date.toISODate()}T${value.startTime}:00`,
      theme: value.theme.trim(),
      special: value.special.trim(),
      offering: value.offering.trim(),
      people: value.people.map((p) => toPersonRequest(p.id, p.task, p.person)),
      copyFrom: this.id ? null : value.copyFrom
    }
  }

  private showError(key: string) {
    this.saving.set(false)
    this.toast.error(this.translate.instant(key))
  }
}

function notBlank(control: AbstractControl): ValidationErrors | null {
  return `${control.value ?? ''}`.trim() ? null : { blank: true }
}
