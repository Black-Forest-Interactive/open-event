import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, untracked } from '@angular/core'
import { Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { AbstractControl, FormArray, FormBuilder, FormControl, FormGroup, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatButtonToggle, MatButtonToggleGroup } from '@angular/material/button-toggle'
import { MatDatepickerModule } from '@angular/material/datepicker'
import { MatDialog } from '@angular/material/dialog'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { DateTime } from 'luxon'
import { concat, defer, map, Observable, switchMap, tap, toArray } from 'rxjs'
import {
  Channel,
  CHANNEL_TYPES,
  ChannelChangeRequest,
  ChannelType,
  GROUP_STATUS,
  GroupChangeRequest,
  GroupStatus,
  GroupType,
  Property,
  Schedule,
  SCHEDULE_FREQUENCIES,
  ScheduleChangeRequest,
  ScheduleFrequency
} from '@open-event/core'
import { AreaService, AudienceService, CategoryService, GroupInfo, GroupService, GroupSiteOption, PropertyService } from '@open-event/portal'
import { AuthService, ConfirmDialogComponent, LoadingBarComponent, toPromise } from '@open-event/shared'
import { AreaMapComponent } from '@open-event/ui'
import { Roles } from '../../../shared/roles'
import { isRating, toSteps } from '../group-property.util'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'
import { getGroupScope, GroupScope } from '../group-scope.util'

const MAX_OPTIONS = 200
const MAIL_PREFIX = 'mailto:'

type ScheduleForm = FormGroup<{ id: FormControl<number>; date: FormControl<DateTime | null>; startTime: FormControl<string>; endTime: FormControl<string>; frequency: FormControl<ScheduleFrequency> }>
type ChannelForm = FormGroup<{ id: FormControl<number>; type: FormControl<ChannelType>; name: FormControl<string>; url: FormControl<string> }>

@Component({
  selector: 'portal-group-edit',
  templateUrl: './group-edit.component.html',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatIconButton,
    MatButtonToggleGroup,
    MatButtonToggle,
    MatDatepickerModule,
    MatFormFieldModule,
    MatIcon,
    MatInput,
    MatSelectModule,
    MatSlideToggle,
    TranslatePipe,
    LoadingBarComponent,
    AreaMapComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupEditComponent {
  private service = inject(GroupService)
  private areaService = inject(AreaService)
  private audienceService = inject(AudienceService)
  private categoryService = inject(CategoryService)
  private propertyService = inject(PropertyService)
  private fb = inject(FormBuilder).nonNullable
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private location = inject(Location)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private authService = inject(AuthService)
  private dashboardService = inject(DashboardService)

  readonly withoutSite = this.authService.hasRole(Roles.GROUP_READ)
  readonly statusOptions = GROUP_STATUS
  readonly frequencies = SCHEDULE_FREQUENCIES
  readonly channelTypes = CHANNEL_TYPES
  readonly isRating = isRating
  readonly toSteps = toSteps

  readonly schedules = new FormArray<ScheduleForm>([])
  readonly channels = new FormArray<ChannelForm>([])
  readonly properties = new FormGroup<Record<string, FormControl<string>>>({})
  readonly fg = this.fb.group({
    type: this.fb.control<GroupType>('HOME'),
    title: ['', [Validators.required, notBlank, Validators.maxLength(255)]],
    shortText: ['', [Validators.required, notBlank, Validators.maxLength(255)]],
    longText: '',
    status: this.fb.control<GroupStatus>('ACTIVE'),
    openForRequests: true,
    maxMembers: new FormControl<number | null>(null, [Validators.min(1), Validators.pattern(/^\d+$/)]),
    areaId: new FormControl<number | null>(null, Validators.required),
    siteId: new FormControl<number | null>(null),
    visibleForAll: false,
    audienceIds: this.fb.control<number[]>([]),
    categoryIds: this.fb.control<number[]>([])
  })

  readonly saving = signal(false)
  private savedId: number | undefined
  private removedSchedules: number[] = []
  private removedChannels: number[] = []

  readonly routeId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')) || undefined)))
  private infoResource = resource({
    params: this.routeId,
    loader: (p) => toPromise(this.service.getGroup(p.params), p.abortSignal)
  })
  private channelResource = resource({
    params: () => (this.info()?.canChangeChannels ? this.routeId() : undefined),
    loader: (p) => toPromise(this.service.getChannels(p.params), p.abortSignal)
  })
  private optionResource = resource({
    loader: (p) =>
      Promise.all([
        toPromise(this.areaService.getAreas(0, MAX_OPTIONS), p.abortSignal),
        toPromise(this.audienceService.getAudiences(0, MAX_OPTIONS), p.abortSignal),
        toPromise(this.categoryService.getCategories(0, MAX_OPTIONS), p.abortSignal),
        toPromise(this.propertyService.getProperties(0, MAX_OPTIONS), p.abortSignal),
        toPromise(this.service.getSites(), p.abortSignal)
      ]).then(([areas, audiences, categories, properties, sites]) => ({ areas: areas.content, audiences: audiences.content, categories: categories.content, properties: properties.content, sites }))
  })

  readonly info = computed(() => (this.infoResource.hasValue() ? this.infoResource.value() : undefined))
  readonly scope = computed<GroupScope>(() => {
    const type = this.info()?.group.type
    return type ? getGroupScope(type) : (this.route.snapshot.data['scope'] ?? 'group')
  })
  readonly teamTypes = computed<GroupType[]>(() => (this.dashboardService.isModuleActive('worship') || this.info()?.group.type === 'KIDS' ? ['TEAM', 'KIDS'] : ['TEAM']))
  readonly options = computed(() => (this.optionResource.hasValue() ? this.optionResource.value() : undefined))
  readonly reloading = computed(() => this.infoResource.isLoading() || this.channelResource.isLoading() || this.optionResource.isLoading())
  readonly ready = signal(false)
  readonly home = computed(() => this.scope() === 'group')
  readonly canChangeChannels = computed(() => !this.routeId() || (this.info()?.canChangeChannels ?? false))
  readonly canChangeSite = computed(() => {
    const site = this.info()?.site
    return !this.home() && (this.options()?.sites.length ?? 0) > 0 && (!site || site.canChange)
  })
  readonly canDelete = computed(() => this.info()?.canDelete ?? false)

  private areaId = toSignal(this.fg.controls.areaId.valueChanges)
  readonly selectedAreas = computed(() => (!this.home() ? [] : (this.options()?.areas ?? [])).filter((a) => a.id === this.areaId()))

  constructor() {
    effect(() => {
      const options = this.options()
      const info = this.info()
      const channels = info && !info.canChangeChannels ? [] : this.channelResource.hasValue() ? this.channelResource.value() : undefined
      if (!options || untracked(this.ready)) return
      if (this.routeId() && (!info?.canEdit || !channels)) return
      this.fillForm(options.properties, options.sites, info, channels ?? [])
      this.ready.set(true)
    })
  }

  cancel() {
    this.location.back()
  }

  toggle(control: FormControl<number[]>, id: number) {
    control.setValue(control.value.includes(id) ? control.value.filter((v) => v !== id) : [...control.value, id])
  }

  addSchedule(schedule?: Schedule) {
    const start = schedule ? DateTime.fromISO(schedule.start) : null
    this.schedules.push(
      this.fb.group(
        {
          id: this.fb.control(schedule?.id ?? 0),
          date: new FormControl<DateTime | null>(start, Validators.required),
          startTime: this.fb.control(start?.toFormat('HH:mm') ?? '19:30', Validators.required),
          endTime: this.fb.control(schedule ? DateTime.fromISO(schedule.finish).toFormat('HH:mm') : '21:30', Validators.required),
          frequency: this.fb.control<ScheduleFrequency>(schedule?.frequency ?? 'WEEKLY')
        },
        { validators: endAfterStart }
      )
    )
  }

  removeSchedule(index: number) {
    const id = this.schedules.at(index).controls.id.value
    if (id) this.removedSchedules.push(id)
    this.schedules.removeAt(index)
  }

  addChannel(channel?: Channel) {
    this.channels.push(
      this.fb.group(
        {
          id: this.fb.control(channel?.id ?? 0),
          type: this.fb.control<ChannelType>(channel?.type ?? 'WHATSAPP'),
          name: this.fb.control(channel?.name ?? '', [Validators.required, notBlank, Validators.maxLength(255)]),
          url: this.fb.control(channel?.url.replace(MAIL_PREFIX, '') ?? '', [Validators.required, Validators.maxLength(240)])
        },
        { validators: validChannelUrl }
      )
    )
  }

  removeChannel(index: number) {
    const id = this.channels.at(index).controls.id.value
    if (id) this.removedChannels.push(id)
    this.channels.removeAt(index)
  }

  save() {
    if (this.saving()) return
    const forms: AbstractControl[] = [this.fg, this.properties, this.schedules, this.channels]
    if (forms.some((f) => f.invalid)) {
      forms.forEach((f) => f.markAllAsTouched())
      this.showError('group.message.invalid')
      return
    }
    this.saving.set(true)
    this.saveGroup()
      .pipe(
        switchMap((id) =>
          concat(...this.scheduleTasks(id), ...this.channelTasks(id), ...this.siteTasks(id)).pipe(
            toArray(),
            map(() => id)
          )
        )
      )
      .subscribe({
        next: (id) => {
          this.saving.set(false)
          this.translate.get(`${this.scope()}.message.saved`).subscribe((msg) => this.toast.success(msg))
          this.router.navigate(['/' + this.scope(), 'details', id], { replaceUrl: true }).then()
        },
        error: () => {
          this.saving.set(false)
          this.showError(`${this.scope()}.message.saveFailed`)
        }
      })
  }

  delete() {
    const id = this.routeId()
    if (!id) return
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: `${this.scope()}.dialog.delete.title`, text: `${this.scope()}.dialog.delete.question` } })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return
        this.saving.set(true)
        this.service.deleteGroup(id).subscribe({
          next: () => {
            this.saving.set(false)
            this.translate.get(`${this.scope()}.message.deleted`).subscribe((msg) => this.toast.success(msg))
            this.router.navigate(['/' + this.scope()], { replaceUrl: true }).then()
          },
          error: () => {
            this.saving.set(false)
            this.showError('action.error')
          }
        })
      })
  }

  private fillForm(properties: Property[], sites: GroupSiteOption[], info: GroupInfo | undefined, channels: Channel[]) {
    const values = new Map(info?.properties.map((p) => [p.property.id, p.value]))
    properties.forEach((p) => {
      const validators = p.type === 'NUMBER' ? [Validators.pattern(/^-?\d+$/), Validators.min(p.minValue ?? -Infinity), Validators.max(p.maxValue ?? Infinity)] : [Validators.maxLength(255)]
      this.properties.addControl(`${p.id}`, this.fb.control(values.get(p.id) ?? '', validators))
    })
    channels.forEach((c) => this.addChannel(c))
    if (!info) {
      if (this.home()) this.addSchedule()
      else this.fg.patchValue({ type: 'TEAM', siteId: sites.length === 1 ? sites[0].id : null })
      if (!this.home() && !this.withoutSite) this.fg.controls.siteId.addValidators(Validators.required)
      return
    }
    if (!info.canManageMembers) this.fg.controls.status.disable()
    this.savedId = info.group.id
    info.schedules.forEach((s) => this.addSchedule(s))
    this.fg.setValue({
      type: info.group.type,
      title: info.group.title,
      shortText: info.group.shortText,
      longText: info.group.longText,
      status: info.group.status,
      openForRequests: info.group.openForRequests,
      maxMembers: info.group.maxMembers,
      areaId: info.group.areaId,
      siteId: info.site?.id ?? null,
      visibleForAll: info.site?.visibleForAll ?? false,
      audienceIds: info.audiences.map((a) => a.id),
      categoryIds: info.categories.map((c) => c.id)
    })
  }

  private saveGroup(): Observable<number> {
    const value = this.fg.getRawValue()
    const properties: Record<number, string> = {}
    Object.entries(this.properties.getRawValue()).forEach(([id, v]) => {
      const text = `${v ?? ''}`.trim()
      if (text) properties[+id] = text
    })
    const request = new GroupChangeRequest(
      value.type,
      value.title.trim(),
      value.shortText.trim(),
      value.longText.trim(),
      value.status,
      value.areaId ?? 0,
      value.categoryIds,
      value.audienceIds,
      properties,
      value.openForRequests,
      value.maxMembers
    )
    const created$ = () => (value.siteId ? this.service.createGroupInSite(value.siteId, request) : this.service.createGroup(request))
    const saved$ = this.savedId ? this.service.updateGroup(this.savedId, request) : created$()
    return saved$.pipe(
      tap((group) => (this.savedId = group.id)),
      map((group) => group.id)
    )
  }

  private siteTasks(groupId: number): Observable<unknown>[] {
    const { siteId, visibleForAll } = this.fg.controls
    if (!this.canChangeSite() || (!siteId.dirty && !visibleForAll.dirty)) return []
    if (!siteId.value && !this.info()?.site) return []
    const task$: Observable<unknown> = siteId.value ? this.service.setSite(groupId, siteId.value, visibleForAll.value) : this.service.removeSite(groupId)
    return [
      task$.pipe(
        tap(() => {
          siteId.markAsPristine()
          visibleForAll.markAsPristine()
        })
      )
    ]
  }

  private scheduleTasks(groupId: number): Observable<unknown>[] {
    const removed = [...this.removedSchedules].map((id) => this.service.removeSchedule(groupId, id).pipe(tap(() => (this.removedSchedules = this.removedSchedules.filter((v) => v !== id)))))
    const changed = this.schedules.controls
      .filter((form) => form.dirty || !form.controls.id.value)
      .map((form) =>
        defer(() => {
          const { id, date, startTime, endTime, frequency } = form.getRawValue()
          const day = date?.toISODate()
          const request = new ScheduleChangeRequest(`${day}T${startTime}:00`, `${day}T${endTime}:00`, frequency)
          return id ? this.service.updateSchedule(groupId, id, request) : this.service.addSchedule(groupId, request)
        }).pipe(tap((schedule) => markSaved(form, schedule.id)))
      )
    return [...removed, ...changed]
  }

  private channelTasks(groupId: number): Observable<unknown>[] {
    const removed = [...this.removedChannels].map((id) => this.service.removeChannel(groupId, id).pipe(tap(() => (this.removedChannels = this.removedChannels.filter((v) => v !== id)))))
    const changed = this.channels.controls
      .filter((form) => form.dirty || !form.controls.id.value)
      .map((form) =>
        defer(() => {
          const { id, type, name, url } = form.getRawValue()
          const request = new ChannelChangeRequest(type, name.trim(), toChannelUrl(type, url))
          return id ? this.service.updateChannel(groupId, id, request) : this.service.addChannel(groupId, request)
        }).pipe(tap((channel) => markSaved(form, channel.id)))
      )
    return [...removed, ...changed]
  }

  private showError(key: string) {
    this.translate.get(key).subscribe((msg) => this.toast.error(msg))
  }
}

function markSaved(form: ScheduleForm | ChannelForm, id: number) {
  form.controls.id.setValue(id)
  form.markAsPristine()
}

function toChannelUrl(type: ChannelType, url: string): string {
  return type === 'MAIL' ? MAIL_PREFIX + url.trim() : url.trim()
}

function notBlank(control: AbstractControl): ValidationErrors | null {
  return `${control.value ?? ''}`.trim() ? null : { blank: true }
}

function endAfterStart(control: AbstractControl): ValidationErrors | null {
  const { startTime, endTime } = control.value
  return !startTime || !endTime || endTime > startTime ? null : { endBeforeStart: true }
}

function validChannelUrl(control: AbstractControl): ValidationErrors | null {
  const { type, url } = control.value
  const value = `${url ?? ''}`.trim()
  if (!value) return null
  const valid = type === 'MAIL' ? /^[^\s@]+@[^\s@]+$/.test(value) : /^https:\/\/[^\s/]+\S*$/.test(value)
  return valid ? null : { url: true }
}
