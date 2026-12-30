import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, input, output, resource, signal } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { RouterLink } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { WorshipInfo, WorshipService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'
import { DateTime } from 'luxon'
import { getDue } from '../worship.util'

@Component({
  selector: 'portal-worship-mail',
  templateUrl: './worship-mail.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class WorshipMailComponent {
  private service = inject(WorshipService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  worship = input.required<WorshipInfo>()
  sent = output<WorshipInfo>()

  readonly sending = signal(false)
  private siteId = computed(() => this.worship().siteId)
  private settingsResource = resource({
    params: this.siteId,
    loader: (p) => toPromise(this.service.getSettings(p.params), p.abortSignal)
  })
  readonly settings = computed(() => (this.settingsResource.hasValue() ? this.settingsResource.value() : undefined))
  readonly names = computed(() => (this.settings()?.recipients ?? []).map((r) => r.name || r.email).join(', '))
  readonly due = computed(() => {
    const settings = this.settings()
    if (!settings || this.worship().sent) return undefined
    const due = getDue(this.worship().start, settings)
    return due && due > DateTime.now() ? due.toJSDate() : undefined
  })

  send() {
    if (this.sending()) return
    this.sending.set(true)
    this.service.sendMail(this.worship().id).subscribe({
      next: (worship) => {
        this.sending.set(false)
        this.toast.success(this.translate.instant('worship.mail.success'))
        this.sent.emit(worship)
      },
      error: () => {
        this.sending.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }
}
