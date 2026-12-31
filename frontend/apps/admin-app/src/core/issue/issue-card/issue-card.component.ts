import { Component, inject, model, ChangeDetectionStrategy } from '@angular/core'
import { Issue } from '@open-event/core'
import { DatePipe } from '@angular/common'
import { RouterLink } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'
import { MatIcon } from '@angular/material/icon'
import { MatButton } from '@angular/material/button'
import { IssueService } from '@open-event/admin'
import { HotToastService } from '@ngxpert/hot-toast'

@Component({
  selector: 'admin-issue-card',
  imports: [DatePipe, MatButton, MatIcon, RouterLink, TranslatePipe],
  templateUrl: './issue-card.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './issue-card.component.scss'
})
export class IssueCardComponent {
  issue = model.required<Issue>()
  loading = false
  private service = inject(IssueService)
  private toast = inject(HotToastService)

  changeStatus(status: string) {
    if (this.loading) return
    this.loading = true
    this.service.updateStatus(this.issue().id, status).subscribe({
      next: (value) => this.handleData(value),
      error: (err) => this.handleError(err)
    })
  }

  private handleData(value: Issue) {
    this.issue.set(value)
    this.loading = false
  }

  private handleError(err: any) {
    if (err) this.toast.error()
    this.loading = false
  }
}
