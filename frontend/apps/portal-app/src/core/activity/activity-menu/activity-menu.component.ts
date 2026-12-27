import { Component, inject, output, signal, viewChild, ChangeDetectionStrategy } from '@angular/core'

import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { TranslatePipe } from '@ngx-translate/core'
import { ActivityListComponent } from '../activity-list/activity-list.component'
import { ActivityService } from '@open-event/portal'
import { MatProgressBar } from '@angular/material/progress-bar'
import { ActivityInfo } from '@open-event/core'
import { PopoverComponent } from '@open-event/ui'
import { HotToastService } from '@ngxpert/hot-toast'
import { switchMap } from 'rxjs'

@Component({
  selector: 'portal-activity-menu',
  imports: [RouterLink, MatButton, PopoverComponent, TranslatePipe, ActivityListComponent, MatProgressBar],
  templateUrl: './activity-menu.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './activity-menu.component.scss'
})
export class ActivityMenuComponent {
  readonly selected = output<ActivityInfo>()
  readonly data = signal<ActivityInfo[]>([])
  readonly reloading = signal(false)
  private service = inject(ActivityService)
  private toast = inject(HotToastService)
  private popover = viewChild.required(PopoverComponent)

  trigger(origin: HTMLElement) {
    this.popover().open(origin)
    this.loadData()
  }

  close() {
    this.popover().close()
  }

  handleMarkReadAll() {
    this.close()
    this.reloading.set(true)
    this.service
      .markReadAll()
      .pipe(switchMap(() => this.service.unreadInfo()))
      .subscribe({
        next: (value) => this.handleData(value),
        error: () => this.handleError()
      })
  }

  handleMarkReadSingle(info: ActivityInfo) {
    this.close()
    this.selected.emit(info)
    if (info.read) return
    this.reloading.set(true)
    this.service
      .markReadSingle(info.activity.id)
      .pipe(switchMap(() => this.service.unreadInfo()))
      .subscribe({
        next: (value) => this.handleData(value),
        error: () => this.handleError()
      })
  }

  private loadData() {
    this.service.unreadInfo().subscribe({
      next: (value) => this.handleData(value),
      error: () => this.handleError()
    })
  }

  private handleData(value: ActivityInfo[]) {
    this.data.set(value)
    this.reloading.set(false)
  }

  private handleError() {
    this.data.set([])
    this.reloading.set(false)
    this.toast.error()
  }
}
