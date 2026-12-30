import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, untracked } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { AbstractControl, FormBuilder, FormControl, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDatepickerModule } from '@angular/material/datepicker'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { DateTime } from 'luxon'
import { map } from 'rxjs'
import {
  APPOINTMENT_REMINDERS,
  AppointmentReminder,
  GROUP_APPOINTMENT_TYPES,
  GroupAppointmentChangeRequest,
  GroupAppointmentInfo,
  GroupAppointmentService,
  GroupAppointmentType,
  GroupService,
  RoomService
} from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, StepperInputComponent } from '@open-event/ui'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'
import { findConflict } from '../group-appointment.util'
import { GroupScope } from '../group-scope.util'

const ACTIVE_BOOKING = ['REQUESTED', 'CONFIRMED']

interface RoomOption {
  id: number
  name: string
  confirmationRequired: boolean
}

@Component({
  selector: 'portal-group-appointment-edit',
  templateUrl: './group-appointment-edit.component.html',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    RouterLink,
    MatButton,
    MatIconButton,
    MatDatepickerModule,
    MatFormFieldModule,
    MatIcon,
    MatInput,
    MatSelectModule,
    MatSlideToggle,
    TranslatePipe,
    LoadingBarComponent,
    AccountDisplayNamePipe,
    StepperInputComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupAppointmentEditComponent {
  private service = inject(GroupAppointmentService)
  private groupService = inject(GroupService)
  private roomService = inject(RoomService)
  private dashboardService = inject(DashboardService)
  private fb = inject(FormBuilder).nonNullable
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly scope: GroupScope = this.route.snapshot.data['scope'] ?? 'group'
  readonly reminders = APPOINTMENT_REMINDERS
  readonly types = GROUP_APPOINTMENT_TYPES
  readonly today = DateTime.now().startOf('day')
  readonly saving = signal(false)
  readonly ready = signal(false)

  readonly fg = this.fb.group(
    {
      type: this.fb.control<GroupAppointmentType>('GENERAL'),
      serviceId: new FormControl<number | null>(null),
      title: ['', [Validators.required, notBlank, Validators.maxLength(255)]],
      message: ['', Validators.maxLength(2000)],
      date: new FormControl<DateTime | null>(null, Validators.required),
      startTime: ['19:00', Validators.required],
      endTime: ['21:00', Validators.required],
      location: ['', Validators.maxLength(255)],
      roomId: new FormControl<number | null>(null),
      searching: false,
      needed: 4,
      allMembers: true,
      accountIds: this.fb.control<number[]>([]),
      maybeAllowed: true,
      reminder: this.fb.control<AppointmentReminder>('DAY_1'),
      respondUntil: new FormControl<DateTime | null>(null),
      askAgain: true
    },
    { validators: [validTimes, validRespondUntil, validSelection] }
  )
  private value = toSignal(this.fg.valueChanges.pipe(map(() => this.fg.getRawValue())), { initialValue: this.fg.getRawValue() })

  readonly params = toSignal(this.route.paramMap.pipe(map((p) => ({ groupId: Number(p.get('id')), appointmentId: Number(p.get('appointmentId')) || undefined }))), { requireSync: true })
  private dataResource = resource({
    params: this.params,
    loader: (p) => this.load(p.params.groupId, p.params.appointmentId, p.abortSignal)
  })
  readonly data = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))
  readonly appointment = computed(() => this.data()?.appointment)
  readonly loading = this.dataResource.isLoading
  readonly untilMin = computed(() => {
    const respondUntil = this.appointment()?.respondUntil
    return respondUntil ? DateTime.min(DateTime.fromISO(respondUntil), this.today) : this.today
  })

  readonly rooms = computed<RoomOption[]>(() => {
    const rooms = (this.data()?.rooms ?? []).map((r) => ({ id: r.id, name: `${r.name} · ${r.siteName}`, confirmationRequired: r.confirmationRequired }))
    const current = this.currentRoom()
    if (!current || rooms.some((r) => r.id === current.id)) return rooms
    return [{ id: current.id, name: current.name, confirmationRequired: false }, ...rooms]
  })
  private currentRoom = computed(() => {
    const room = this.appointment()?.room
    return room && ACTIVE_BOOKING.includes(room.status) ? room : undefined
  })
  readonly selectedRoom = computed(() => this.rooms().find((r) => r.id === this.value().roomId))

  private period = computed(
    () => {
      const { date, startTime, endTime } = this.value()
      const day = date?.isValid ? date.toISODate() : null
      return day && startTime && endTime && endTime > startTime ? { day, start: `${day}T${startTime}:00`, finish: `${day}T${endTime}:00` } : undefined
    },
    { equal: (a, b) => a?.start === b?.start && a?.finish === b?.finish }
  )
  private bookingParams = computed(
    () => {
      const day = this.period()?.day
      const roomId = this.selectedRoom()?.id
      return day && roomId ? { day, roomId } : undefined
    },
    { equal: (a, b) => a?.day === b?.day && a?.roomId === b?.roomId }
  )
  private bookingResource = resource({
    params: this.bookingParams,
    loader: (p) => toPromise(this.roomService.getBookings(p.params.roomId, p.params.day, p.params.day), p.abortSignal)
  })
  readonly checked = computed(() => !!this.period() && this.bookingResource.hasValue())
  readonly conflict = computed(() => {
    const period = this.period()
    if (!period || !this.bookingResource.hasValue()) return undefined
    return findConflict(this.bookingResource.value(), period.start, period.finish, this.currentRoom()?.bookingId)
  })
  readonly resetsAnswers = computed(() => {
    const appointment = this.appointment()
    const period = this.period()
    if (!appointment || !period || appointment.yes + appointment.maybe + appointment.no === 0) return false
    return !isSame(appointment.start, period.start) || !isSame(appointment.finish, period.finish)
  })

  constructor() {
    effect(() => {
      const data = this.data()
      if (!data || untracked(this.ready)) return
      const { appointmentId } = untracked(this.params)
      if (!data.info.canManageMembers || (appointmentId ? !data.appointment?.canManage : data.info.group.status !== 'ACTIVE')) return
      if (data.appointment) this.fillForm(data.appointment, data.accountIds)
      else if (data.info.group.type === 'TEAM' && this.route.snapshot.queryParamMap.get('type') === 'SERVICE') this.fg.controls.type.setValue('SERVICE')
      this.ready.set(true)
    })
  }

  goBack() {
    this.location.back()
  }

  toggleMember(accountId: number) {
    const control = this.fg.controls.accountIds
    control.setValue(control.value.includes(accountId) ? control.value.filter((id) => id !== accountId) : [...control.value, accountId])
    control.markAsTouched()
  }

  save() {
    if (this.saving()) return
    const period = this.period()
    if (this.fg.invalid || !period || this.conflict()) {
      this.fg.markAllAsTouched()
      this.showError(this.conflict() ? 'appointment.room.occupiedShort' : 'group.message.invalid')
      return
    }
    const { groupId, appointmentId } = this.params()
    const request = this.toRequest(period.start, period.finish)
    this.saving.set(true)
    const save$ = appointmentId ? this.service.updateAppointment(groupId, appointmentId, request) : this.service.createAppointment(groupId, request)
    save$.subscribe({
      next: () => {
        this.toast.success(this.translate.instant(appointmentId ? 'appointment.message.saved' : 'appointment.message.created'))
        this.router.navigate(['/' + this.scope, 'details', groupId], { replaceUrl: true }).then()
      },
      error: () => {
        this.saving.set(false)
        this.showError('appointment.message.saveFailed')
        this.bookingResource.reload()
      }
    })
  }

  private toRequest(start: string, finish: string): GroupAppointmentChangeRequest {
    const value = this.fg.getRawValue()
    const respondUntil = value.respondUntil?.toISODate() ?? null
    return {
      appointment: {
        title: value.title.trim(),
        message: value.message.trim(),
        start,
        finish,
        location: value.location.trim(),
        needed: value.searching ? value.needed : null,
        respondUntil,
        maybeAllowed: value.maybeAllowed,
        askAgain: !!respondUntil && value.askAgain,
        reminder: value.reminder
      },
      allMembers: value.allMembers,
      accountIds: value.allMembers ? [] : value.accountIds,
      roomId: value.roomId,
      type: value.type,
      serviceId: value.type === 'SERVICE' ? value.serviceId : null
    }
  }

  private async load(groupId: number, appointmentId: number | undefined, signal: AbortSignal) {
    await this.dashboardService.waitForMenu()
    const [info, members, appointments, rooms] = await Promise.all([
      toPromise(this.groupService.getGroup(groupId), signal),
      toPromise(this.groupService.getMembers(groupId), signal),
      appointmentId ? toPromise(this.service.getAppointments(groupId), signal) : [],
      this.dashboardService.isModuleActive('site') ? toPromise(this.roomService.getRooms(), signal) : []
    ])
    const appointment = appointments.find((a) => a.id === appointmentId)
    const answers = appointment?.canManage && !appointment.allMembers ? await toPromise(this.service.getAnswers(groupId, appointment.id), signal) : []
    const team = info.group.type === 'TEAM' && info.canManageMembers && ['worship', 'site'].every((module) => this.dashboardService.isModuleActive(module))
    const services = team ? await toPromise(this.service.getServices(groupId), signal) : []
    const linked = appointment?.service
    const active = members.filter((m) => m.status === 'ACTIVE')
    return {
      info,
      members: active,
      appointment,
      services: linked && !services.some((s) => s.id === linked.id) ? [linked, ...services] : services,
      accountIds: answers.map((a) => a.account.id).filter((id) => active.some((m) => m.account.id === id)),
      rooms: rooms.filter((r) => r.groups.some((g) => g.id === groupId))
    }
  }

  private fillForm(appointment: GroupAppointmentInfo, accountIds: number[]) {
    const start = DateTime.fromISO(appointment.start)
    this.fg.patchValue({
      type: appointment.type,
      serviceId: appointment.service?.id ?? null,
      title: appointment.title,
      message: appointment.message,
      date: start.startOf('day'),
      startTime: start.toFormat('HH:mm'),
      endTime: DateTime.fromISO(appointment.finish).toFormat('HH:mm'),
      location: appointment.location,
      roomId: this.currentRoom()?.id ?? null,
      searching: !!appointment.needed,
      needed: appointment.needed ?? 4,
      allMembers: appointment.allMembers,
      accountIds,
      maybeAllowed: appointment.maybeAllowed,
      reminder: appointment.reminder,
      respondUntil: appointment.respondUntil ? DateTime.fromISO(appointment.respondUntil) : null,
      askAgain: appointment.askAgain || !appointment.respondUntil
    })
  }

  private showError(key: string) {
    this.toast.error(this.translate.instant(key))
  }
}

function isSame(a: string, b: string): boolean {
  return DateTime.fromISO(a).toMillis() === DateTime.fromISO(b).toMillis()
}

function notBlank(control: AbstractControl): ValidationErrors | null {
  return `${control.value ?? ''}`.trim() ? null : { blank: true }
}

function validTimes(control: AbstractControl): ValidationErrors | null {
  const { date, startTime, endTime } = control.value
  if (!startTime || !endTime) return null
  if (endTime <= startTime) return { endBeforeStart: true }
  return date?.isValid && DateTime.fromISO(`${date.toISODate()}T${startTime}`) <= DateTime.now() ? { past: true } : null
}

function validRespondUntil(control: AbstractControl): ValidationErrors | null {
  const { date, respondUntil } = control.value
  return date?.isValid && respondUntil?.isValid && respondUntil.startOf('day') > date.startOf('day') ? { respondUntil: true } : null
}

function validSelection(control: AbstractControl): ValidationErrors | null {
  const { allMembers, accountIds } = control.value
  return allMembers || accountIds.length > 0 ? null : { selection: true }
}
