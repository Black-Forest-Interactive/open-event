import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { AbstractControl, FormControl, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms'
import { ActivatedRoute } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { map, Observable } from 'rxjs'
import { PublicRoomRequest, PublicRoomRequestStatus, RoomService } from '@open-event/external'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { isNotFound } from '../../event/event-load-error/event-load-error.component'

const STATUS_ICONS: Record<PublicRoomRequestStatus, string> = {
  REQUESTED: 'pending_actions',
  CONFIRMED: 'event_available',
  REJECTED: 'event_busy',
  EXPIRED: 'timer_off',
  CANCELED: 'event_busy'
}

@Component({
  selector: 'app-room-approval',
  templateUrl: './room-approval.component.html',
  imports: [DatePipe, ReactiveFormsModule, MatButton, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class RoomApprovalComponent {
  private service = inject(RoomService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private token = toSignal(inject(ActivatedRoute).paramMap.pipe(map((p) => p.get('token') ?? undefined)))

  private requestResource = resource({
    params: this.token,
    loader: (p) => toPromise(this.service.getRequest(p.params), p.abortSignal)
  })

  readonly loading = this.requestResource.isLoading
  readonly failed = computed(() => !!this.requestResource.error())
  readonly notFound = computed(() => isNotFound(this.requestResource.error()))
  readonly request = linkedSignal<PublicRoomRequest | undefined>(() => (this.requestResource.hasValue() ? this.requestResource.value() : undefined))
  readonly open = computed(() => this.request()?.status === 'REQUESTED')
  readonly icon = computed(() => STATUS_ICONS[this.request()?.status ?? 'REQUESTED'])
  readonly available = computed(() => this.request()?.occurrences.filter((o) => o.available).length ?? 0)
  readonly processing = signal(false)
  readonly rejecting = signal(false)
  readonly reason = new FormControl('', { nonNullable: true, validators: [Validators.required, notBlank, Validators.maxLength(255)] })

  reload() {
    this.requestResource.reload()
  }

  confirm() {
    const token = this.token()
    if (token) this.run(this.service.confirm(token))
  }

  reject() {
    if (this.reason.invalid) {
      this.reason.markAsTouched()
      return
    }
    const token = this.token()
    if (token) this.run(this.service.reject(token, this.reason.value.trim()))
  }

  private run(action: Observable<PublicRoomRequest>) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: (value) => {
        this.request.set(value)
        this.rejecting.set(false)
        this.processing.set(false)
      },
      error: () => {
        this.translate.get('room.message.failed').subscribe((msg) => this.toast.error(msg))
        this.processing.set(false)
        this.reload()
      }
    })
  }
}

function notBlank(control: AbstractControl): ValidationErrors | null {
  return `${control.value ?? ''}`.trim() ? null : { blank: true }
}
