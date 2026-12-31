import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { RouterLink } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { NoticeInfo, NoticeService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'
import { NoticePriceComponent } from '../notice-price/notice-price.component'

@Component({
  selector: 'portal-notice-requests',
  templateUrl: './notice-requests.component.html',
  imports: [DatePipe, ReactiveFormsModule, RouterLink, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, LoadingBarComponent, NoticePriceComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class NoticeRequestsComponent {
  private service = inject(NoticeService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  private requestResource = resource({
    loader: (p) => toPromise(this.service.getRequests(), p.abortSignal)
  })

  readonly reasons = ['commercial', 'rules', 'duplicate']
  readonly loading = this.requestResource.isLoading
  readonly failed = computed(() => !!this.requestResource.error())
  readonly requests = linkedSignal<NoticeInfo[] | undefined, NoticeInfo[]>({
    source: () => (this.requestResource.hasValue() ? this.requestResource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value ?? []
  })
  readonly processing = signal(false)
  readonly rejecting = signal<number | undefined>(undefined)
  readonly reason = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)] })

  reload() {
    this.requestResource.reload()
  }

  ask(notice: NoticeInfo) {
    this.reason.reset()
    this.rejecting.set(notice.id)
  }

  selectReason(key: string) {
    this.reason.setValue(this.translate.instant(`notice.request.reasons.${key}`))
  }

  confirm(notice: NoticeInfo) {
    this.run(this.service.confirm(notice.id), 'notice.message.confirmed')
  }

  dismiss(notice: NoticeInfo) {
    this.run(this.service.dismissReports(notice.id), 'notice.message.dismissed')
  }

  reject(notice: NoticeInfo) {
    if (this.reason.invalid) {
      this.reason.markAsTouched()
      return
    }
    this.run(this.service.reject(notice.id, this.reason.value.trim()), notice.reports.length > 0 ? 'notice.message.takenDown' : 'notice.message.rejected')
  }

  private run(action: Observable<unknown>, messageKey: string) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: () => {
        this.toast.success(this.translate.instant(messageKey))
        this.rejecting.set(undefined)
        this.finish()
      },
      error: () => {
        this.toast.error(this.translate.instant('action.error'))
        this.finish()
      }
    })
  }

  private finish() {
    this.processing.set(false)
    this.reload()
  }
}
