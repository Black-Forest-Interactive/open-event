import { DatePipe } from '@angular/common'
import { HttpErrorResponse } from '@angular/common/http'
import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SiteVisitCode, SiteVisitCodeService } from '@open-event/admin'
import { download, toPromise } from '@open-event/shared'
import { QrCodeComponent } from '@open-event/ui'
import { catchError, Observable, of, throwError } from 'rxjs'

type Confirmation = 'renew' | 'remove'

@Component({
  selector: 'admin-site-visit-code',
  templateUrl: './site-visit-code.component.html',
  imports: [DatePipe, MatButton, MatIcon, TranslatePipe, QrCodeComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SiteVisitCodeComponent {
  private service = inject(SiteVisitCodeService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly siteId = input.required<number>()

  private codeResource = resource({
    params: this.siteId,
    loader: (p) => toPromise(this.load(p.params), p.abortSignal)
  })

  readonly processing = signal(false)
  readonly loading = this.codeResource.isLoading
  readonly failed = computed(() => !!this.codeResource.error())
  readonly code = computed(() => (this.codeResource.hasValue() ? this.codeResource.value() : null))
  readonly confirming = linkedSignal<number, Confirmation | undefined>({ source: this.siteId, computation: () => undefined })

  create() {
    this.run(this.service.createCode(this.siteId()), (code) => this.codeResource.set(code), 'site.visitCode.message.createFailed')
  }

  confirm(type: Confirmation) {
    this.confirming.set(undefined)
    if (type === 'renew') this.create()
    else this.run(this.service.deleteCode(this.siteId()), () => this.codeResource.set(null), 'site.visitCode.message.failed')
  }

  print() {
    this.run(this.service.getPdf(this.siteId()), (response) => download(response), 'site.visitCode.message.failed')
  }

  private load(siteId: number): Observable<SiteVisitCode | null> {
    return this.service.getCode(siteId).pipe(catchError((error) => (error instanceof HttpErrorResponse && error.status === 404 ? of(null) : throwError(() => error))))
  }

  private run<T>(action: Observable<T>, success: (value: T) => void, message: string) {
    if (this.processing()) return
    const siteId = this.siteId()
    this.processing.set(true)
    action.subscribe({
      next: (value) => {
        this.processing.set(false)
        if (siteId === this.siteId()) success(value)
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant(message))
      }
    })
  }
}
