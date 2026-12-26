import { Component, inject, input, output, signal, ChangeDetectionStrategy } from '@angular/core'
import { MatTooltip } from '@angular/material/tooltip'
import { TranslatePipe } from '@ngx-translate/core'
import { Activity, ActivityInfo } from '@open-event/core'
import { ActivityService } from '@open-event/portal'

@Component({
  selector: 'portal-activity-read',
  templateUrl: './activity-read.component.html',
  styleUrl: './activity-read.component.scss',
  imports: [MatTooltip, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ActivityReadComponent {
  info = input.required<ActivityInfo>()
  changed = output<ActivityInfo>()
  readonly reloading = signal(false)
  private service = inject(ActivityService)

  markRead() {
    if (this.reloading()) return
    this.reloading.set(true)
    this.service.markReadSingle(this.info().activity.id).subscribe({
      next: (value) => this.handleData(value),
      error: () => this.reloading.set(false)
    })
  }

  private handleData(value: Activity) {
    this.info().activity = value
    this.info().read = true
    this.reloading.set(false)
    this.changed.emit(this.info())
  }
}
