import { Component, ElementRef, inject, ChangeDetectionStrategy } from '@angular/core'
import { Router } from '@angular/router'
import { Activity } from '@open-event/core'
import { ActivityIndicatorComponent } from '../activity-indicator/activity-indicator.component'
import { ActivityMenuComponent } from '../activity-menu/activity-menu.component'

@Component({
  selector: 'portal-activity-button',
  templateUrl: './activity-button.component.html',
  styleUrl: './activity-button.component.scss',
  imports: [ActivityIndicatorComponent, ActivityMenuComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ActivityButtonComponent {
  readonly host = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement
  private router = inject(Router)

  navigateToSource(activity: Activity) {
    if (activity.source === 'event' || activity.source === 'registration') {
      this.router.navigate(['event', 'details', activity.referenceId]).then()
    } else if (activity.source === 'group') {
      this.router.navigate(['group', 'details', activity.referenceId]).then()
    } else if (activity.type === 'room.booking.canceled') {
      this.router.navigate(['room', 'details', activity.referenceId]).then()
    } else if (activity.source === 'room') {
      this.router.navigate(['room', activity.type === 'room.booking.requested' ? 'requests' : 'own']).then()
    } else if (activity.type === 'notice.requested' || activity.type === 'notice.reported') {
      this.router.navigate(['notice', 'requests']).then()
    } else if (activity.source === 'notice') {
      this.router.navigate(['notice', 'own'], { queryParams: { notice: activity.referenceId } }).then()
    }
  }
}
