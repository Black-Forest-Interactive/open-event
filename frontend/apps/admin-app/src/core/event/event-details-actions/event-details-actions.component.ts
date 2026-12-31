import { Component, computed, inject, input, output, signal, ChangeDetectionStrategy } from '@angular/core'
import { EventInfo } from '@open-event/core'
import { EventService, ExportService } from '@open-event/admin'
import { download } from '@open-event/shared'
import { MatDialog } from '@angular/material/dialog'
import { Router, RouterLink } from '@angular/router'
import { HotToastService } from '@ngxpert/hot-toast'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { MatProgressSpinner } from '@angular/material/progress-spinner'
import { MatCard } from '@angular/material/card'
import { ConfirmService } from '../../../shared/confirm.service'
import { EventCancelDialogComponent } from '../event-cancel-dialog/event-cancel-dialog.component'

const STATUS_ICON: Record<string, string> = { DRAFT: 'edit_note', ACTIVE: 'check_circle', CANCELED: 'cancel', ENDED: 'event_busy' }

@Component({
  selector: 'admin-event-details-actions',
  imports: [RouterLink, TranslatePipe, MatButton, MatIcon, MatSlideToggle, MatProgressSpinner, MatCard],
  templateUrl: './event-details-actions.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-details-actions.component.scss'
})
export class EventDetailsActionsComponent {
  event = input.required<EventInfo>()
  changed = output()

  private service = inject(EventService)
  private exportService = inject(ExportService)
  private dialog = inject(MatDialog)
  private confirm = inject(ConfirmService)
  private router = inject(Router)
  private toast = inject(HotToastService)
  private translation = inject(TranslateService)

  featuring = signal(false)
  exporting = signal(false)
  publishing = signal(false)
  copied = signal(false)
  private copyTimeout?: ReturnType<typeof setTimeout>

  readonly status = computed(() => this.event().event.status)
  readonly statusIcon = computed(() => STATUS_ICON[this.status()] ?? 'help')
  readonly cancelable = computed(() => this.status() !== 'CANCELED' && this.status() !== 'ENDED')

  readonly featured = computed(() => this.event().event.featured)
  readonly shareUrl = computed(() => this.event().share?.url ?? '')

  toggleFeatured() {
    if (this.featuring()) return
    this.featuring.set(true)
    this.service.setFeatured(this.event().event.id, !this.featured()).subscribe({
      next: () => {
        this.featuring.set(false)
        this.changed.emit()
      },
      error: () => {
        this.featuring.set(false)
        this.translation.get('event.message.error').subscribe((t) => this.toast.error(t))
      }
    })
  }

  copyShare() {
    const url = this.shareUrl()
    if (!url) return
    navigator.clipboard?.writeText(url)
    this.copied.set(true)
    clearTimeout(this.copyTimeout)
    this.copyTimeout = setTimeout(() => this.copied.set(false), 1600)
  }

  publish() {
    if (this.publishing()) return
    this.publishing.set(true)
    this.service.publish(this.event().event.id).subscribe({
      next: () => {
        this.publishing.set(false)
        this.toast.success(this.translation.instant('event.message.published'))
        this.changed.emit()
      },
      error: () => {
        this.publishing.set(false)
        this.toast.error(this.translation.instant('event.message.error'))
      }
    })
  }

  cancelEvent() {
    this.dialog
      .open(EventCancelDialogComponent, { width: '400px', data: this.event().event })
      .afterClosed()
      .subscribe((result) => {
        if (result) this.changed.emit()
      })
  }

  deleteEvent() {
    const { id, title } = this.event().event
    this.confirm
      .run({ title: 'event.dialog.delete.title', text: 'event.dialog.delete.question', details: [title] }, () => this.service.deleteEvent(id))
      .subscribe(() => this.router.navigate(['event']))
  }

  exportEvent() {
    if (this.exporting()) return
    this.exporting.set(true)
    this.exportService.exportEvent(this.event().event.id).subscribe({
      next: (response) => {
        download(response)
        this.exporting.set(false)
      },
      error: () => {
        this.exporting.set(false)
        this.toast.error(this.translation.instant('event.message.error'))
      }
    })
  }
}
