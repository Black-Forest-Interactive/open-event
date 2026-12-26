import { Component, ChangeDetectionStrategy } from '@angular/core'
import { ActivityTableComponent } from './activity-table/activity-table.component'

@Component({
  selector: 'portal-activity',
  imports: [ActivityTableComponent],
  templateUrl: './activity.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './activity.component.scss'
})
export class ActivityComponent {}
