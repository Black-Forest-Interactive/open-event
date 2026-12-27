import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { AbstractControl, FormControl, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms'
import { RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Observable } from 'rxjs'
import { RoomRequestInfo, RoomService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'

@Component({
  selector: 'portal-room-requests',
  templateUrl: './room-requests.component.html',
  imports: [DatePipe, ReactiveFormsModule, RouterLink, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RoomRequestsComponent {
  private service = inject(RoomService)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  private requestResource = resource({
    loader: (p) => toPromise(this.service.getRequests(), p.abortSignal)
  })

  readonly reloading = this.requestResource.isLoading
  readonly failed = computed(() => !!this.requestResource.error())
  readonly requests = linkedSignal<RoomRequestInfo[] | undefined, RoomRequestInfo[]>({
    source: () => (this.requestResource.hasValue() ? this.requestResource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value ?? []
  })
  readonly processing = signal(false)
  readonly rejecting = signal<number | undefined>(undefined)
  readonly reason = new FormControl('', { nonNullable: true, validators: [Validators.required, notBlank, Validators.maxLength(255)] })

  goBack() {
    this.location.back()
  }

  reload() {
    this.requestResource.reload()
  }

  countAvailable(request: RoomRequestInfo): number {
    return request.occurrences.filter((o) => o.available).length
  }

  ask(request: RoomRequestInfo) {
    this.reason.reset()
    this.rejecting.set(request.bookingId)
  }

  confirm(request: RoomRequestInfo) {
    this.run(request.seriesId ? this.service.confirmSeries(request.seriesId) : this.service.confirmBooking(request.bookingId), 'room.message.requestConfirmed')
  }

  reject(request: RoomRequestInfo) {
    if (this.reason.invalid) {
      this.reason.markAsTouched()
      return
    }
    const reason = this.reason.value.trim()
    this.run(request.seriesId ? this.service.rejectSeries(request.seriesId, reason) : this.service.rejectBooking(request.bookingId, reason), 'room.message.requestRejected')
  }

  private run(action: Observable<unknown>, messageKey: string) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: () => {
        this.translate.get(messageKey).subscribe((msg) => this.toast.success(msg))
        this.rejecting.set(undefined)
        this.finish()
      },
      error: () => {
        this.translate.get('room.message.requestFailed').subscribe((msg) => this.toast.error(msg))
        this.finish()
      }
    })
  }

  private finish() {
    this.processing.set(false)
    this.reload()
  }
}

function notBlank(control: AbstractControl): ValidationErrors | null {
  return `${control.value ?? ''}`.trim() ? null : { blank: true }
}
