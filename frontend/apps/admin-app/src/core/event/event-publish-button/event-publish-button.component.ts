import { Component, inject, input, output, computed, ChangeDetectionStrategy } from '@angular/core'
import { Event } from '@open-event/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { EventService } from '@open-event/admin'
import { MatIcon } from '@angular/material/icon'
import { MatProgressSpinner } from '@angular/material/progress-spinner'
import { MatMiniFabButton } from '@angular/material/button'
import { TranslatePipe } from '@ngx-translate/core'

@Component({
  selector: 'admin-event-publish-button',
  imports: [MatIcon, MatProgressSpinner, MatMiniFabButton, TranslatePipe],
  templateUrl: './event-publish-button.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './event-publish-button.component.scss'
})
export class EventPublishButtonComponent {
  data = input.required<Event>()
  publishing = false
  changed = output<Event>()
  private service = inject(EventService)
  private toastService = inject(HotToastService)

  readonly published = computed(() => this.data().published)

  publish() {
    if (this.publishing) return
    this.publishing = true
    this.service.publish(this.data().id).subscribe({
      next: (d) => {
        this.changed.emit(d)
        this.publishing = false
      },
      error: () => {
        this.toastService.error()
        this.publishing = false
      }
    })
  }
}
