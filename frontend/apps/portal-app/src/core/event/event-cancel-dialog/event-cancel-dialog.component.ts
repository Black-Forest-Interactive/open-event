import { Component, inject, signal, ChangeDetectionStrategy } from '@angular/core'
import { FormsModule } from '@angular/forms'
import { Router } from '@angular/router'
import { MAT_DIALOG_DATA, MatDialogClose, MatDialogRef, MatDialogTitle } from '@angular/material/dialog'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Event } from '@open-event/core'
import { EventService } from '@open-event/portal'
import { EventStripComponent } from '@open-event/ui'

@Component({
  selector: 'portal-event-cancel-dialog',
  templateUrl: './event-cancel-dialog.component.html',
  imports: [FormsModule, MatDialogTitle, MatButton, MatIconButton, MatIcon, MatDialogClose, MatFormField, MatLabel, MatInput, TranslatePipe, EventStripComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventCancelDialogComponent {
  private data = inject<{ event: Event; category?: string }>(MAT_DIALOG_DATA)
  private dialogRef = inject(MatDialogRef<EventCancelDialogComponent>)
  private eventService = inject(EventService)
  private router = inject(Router)
  private toast = inject(HotToastService)
  private translateService = inject(TranslateService)

  readonly event = this.data.event
  readonly category = this.data.category ?? ''
  readonly reason = signal('')
  readonly cancelling = signal(false)

  cancel() {
    if (this.cancelling() || !this.reason().trim()) return
    this.cancelling.set(true)

    this.eventService.cancel(this.event.id, this.reason()).subscribe({
      next: () => {
        this.cancelling.set(false)
        this.dialogRef.close(true)
        this.translateService.get('event.cancel.message.done').subscribe((t) => this.toast.success(t))
        this.router.navigate(['/event/own'])
      },
      error: () => {
        this.cancelling.set(false)
        this.translateService.get('action.error').subscribe((t) => this.toast.error(t))
      }
    })
  }
}
