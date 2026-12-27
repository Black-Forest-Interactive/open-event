import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, resource, signal, untracked, viewChild } from '@angular/core'
import { DatePipe } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { AbstractControl, FormBuilder, FormControl, FormGroupDirective, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatDatepickerModule } from '@angular/material/datepicker'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { DateTime } from 'luxon'
import { map, Observable } from 'rxjs'
import { SCHEDULE_FREQUENCIES, ScheduleFrequency } from '@open-event/core'
import { RoomBookingChangeRequest, RoomBookingInfo, RoomBookingSeriesChangeRequest, RoomInfo, RoomService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'

const PREVIEW_TITLE = '-'

@Component({
  selector: 'portal-room-booking',
  templateUrl: './room-booking.component.html',
  imports: [DatePipe, ReactiveFormsModule, MatButton, MatDatepickerModule, MatFormFieldModule, MatIcon, MatInput, MatSelectModule, MatSlideToggle, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RoomBookingComponent {
  private service = inject(RoomService)
  private fb = inject(FormBuilder).nonNullable
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  room = input.required<RoomInfo>()
  booked = output<string>()

  readonly frequencies = SCHEDULE_FREQUENCIES
  readonly today = DateTime.now().startOf('day')
  readonly saving = signal(false)
  readonly fg = this.fb.group(
    {
      groupId: new FormControl<number | null>(null, Validators.required),
      title: ['', [Validators.required, notBlank, Validators.maxLength(255)]],
      date: new FormControl<DateTime | null>(null, Validators.required),
      startTime: ['19:00', Validators.required],
      endTime: ['21:00', Validators.required],
      repeat: false,
      frequency: this.fb.control<ScheduleFrequency>('WEEKLY'),
      validUntil: new FormControl<DateTime | null>(null)
    },
    { validators: [validTimes, validSeries] }
  )

  private formDirective = viewChild.required(FormGroupDirective)
  private value = toSignal(this.fg.valueChanges.pipe(map(() => this.fg.getRawValue())), { initialValue: this.fg.getRawValue() })
  readonly repeat = computed(() => this.value().repeat)
  readonly firstDate = computed(() => this.value().date ?? this.today)
  readonly lastDate = computed(() => this.firstDate().plus({ years: 1 }))

  private previewRequest = computed(
    () => {
      const value = this.value()
      if (!value.date || !value.startTime || !value.endTime || this.fg.hasError('endBeforeStart') || this.fg.hasError('past') || this.fg.hasError('validUntil')) return undefined
      return { roomId: this.room().id, request: this.toSeriesRequest(PREVIEW_TITLE) }
    },
    { equal: (a, b) => JSON.stringify(a) === JSON.stringify(b) }
  )
  private previewResource = resource({
    params: this.previewRequest,
    loader: (p) => toPromise(this.service.previewSeries(p.params.roomId, p.params.request), p.abortSignal)
  })
  readonly previewing = this.previewResource.isLoading
  readonly preview = computed(() => (this.previewResource.hasValue() ? this.previewResource.value() : []))
  readonly available = computed(() => this.preview().filter((o) => o.available))
  readonly occupied = computed(() => this.preview().length > 0 && this.available().length === 0)

  constructor() {
    effect(() => {
      const groups = this.room().groups
      untracked(() => this.fg.controls.groupId.setValue(groups.length === 1 ? groups[0].id : null))
    })
  }

  refresh() {
    this.previewResource.reload()
  }

  save() {
    const { groupId, date } = this.fg.getRawValue()
    if (this.saving()) return
    if (this.fg.invalid || !groupId || !date) {
      this.fg.markAllAsTouched()
      return
    }
    this.saving.set(true)
    this.book(groupId).subscribe({
      next: (bookings) => {
        this.saving.set(false)
        const requested = bookings.some((b) => b.status === 'REQUESTED')
        const key = bookings.length > 1 ? 'room.message.series' : 'room.message.booking'
        this.translate.get(key + (requested ? 'Requested' : 'Booked'), { count: bookings.length }).subscribe((msg) => this.toast.success(msg))
        this.resetForm(groupId)
        this.booked.emit(bookings.at(0)?.start ?? date.toISODate() ?? '')
      },
      error: () => {
        this.saving.set(false)
        this.translate.get('room.message.bookingFailed').subscribe((msg) => this.toast.error(msg))
        this.refresh()
      }
    })
  }

  private book(groupId: number): Observable<RoomBookingInfo[]> {
    const request = this.toSeriesRequest(this.fg.controls.title.value.trim())
    if (this.fg.controls.repeat.value) return this.service.createSeries(this.room().id, groupId, request)
    return this.service.createBooking(this.room().id, groupId, new RoomBookingChangeRequest(request.title, request.start, request.finish)).pipe(map((booking) => [booking]))
  }

  private toSeriesRequest(title: string): RoomBookingSeriesChangeRequest {
    const { date, startTime, endTime, repeat, frequency, validUntil } = this.fg.getRawValue()
    const day = date?.toISODate() ?? ''
    return new RoomBookingSeriesChangeRequest(title, `${day}T${startTime}:00`, `${day}T${endTime}:00`, frequency, (repeat && validUntil?.toISODate()) || day)
  }

  private resetForm(groupId: number) {
    const { startTime, endTime } = this.fg.getRawValue()
    this.formDirective().resetForm({ groupId, startTime, endTime })
  }
}

function notBlank(control: AbstractControl): ValidationErrors | null {
  return `${control.value ?? ''}`.trim() ? null : { blank: true }
}

function validTimes(control: AbstractControl): ValidationErrors | null {
  const { date, startTime, endTime } = control.value
  if (!startTime || !endTime) return null
  if (endTime <= startTime) return { endBeforeStart: true }
  return date?.isValid && DateTime.fromISO(`${date.toISODate()}T${startTime}`) < DateTime.now() ? { past: true } : null
}

function validSeries(control: AbstractControl): ValidationErrors | null {
  const { date, repeat, validUntil } = control.value
  if (!repeat) return null
  if (!validUntil) return { validUntil: true }
  return date && (validUntil < date || validUntil > date.plus({ years: 1 })) ? { validUntil: true } : null
}
