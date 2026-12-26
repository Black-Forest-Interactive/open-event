import { Component, inject, output, signal, ChangeDetectionStrategy } from '@angular/core'
import { ActivityService } from '@open-event/portal'
import { interval, startWith, switchMap } from 'rxjs'
import { takeUntilDestroyed } from '@angular/core/rxjs-interop'
import { MatBadge } from '@angular/material/badge'
import { MatIcon } from '@angular/material/icon'
import { RouterLink } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'

@Component({
  selector: 'portal-activity-indicator',
  imports: [MatBadge, MatIcon, RouterLink, TranslatePipe],
  templateUrl: './activity-indicator.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './activity-indicator.component.scss'
})
export class ActivityIndicatorComponent {
  readonly unreadMessages = signal<number>(0)
  readonly clicked = output<MouseEvent>()
  private service = inject(ActivityService)

  constructor() {
    interval(10000)
      .pipe(
        startWith(0),
        switchMap(() => this.service.unreadAmount()),
        takeUntilDestroyed()
      )
      .subscribe((value) => this.unreadMessages.set(value))
  }
}
