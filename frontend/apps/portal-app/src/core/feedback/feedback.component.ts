import { Component, inject, signal, ChangeDetectionStrategy } from '@angular/core'

import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { FeedbackChangeRequest } from '@open-event/core'
import { FeedbackFormComponent } from '@open-event/ui'
import { FeedbackService } from '@open-event/portal'
import { TranslatePipe } from '@ngx-translate/core'
import { LoadingBarComponent } from '@open-event/shared'
import { HotToastService } from '@ngxpert/hot-toast'

@Component({
  selector: 'portal-feedback',
  imports: [MatButton, MatIcon, FeedbackFormComponent, TranslatePipe, LoadingBarComponent],
  templateUrl: './feedback.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './feedback.component.scss'
})
export class FeedbackComponent {
  readonly loading = signal(false)
  readonly sent = signal(false)
  private service = inject(FeedbackService)
  private toast = inject(HotToastService)

  submit(request: FeedbackChangeRequest) {
    if (this.loading()) return
    this.loading.set(true)
    this.service.createFeedback(request).subscribe({
      next: () => {
        this.sent.set(true)
        this.loading.set(false)
      },
      error: () => {
        this.toast.error()
        this.loading.set(false)
      }
    })
  }
}
