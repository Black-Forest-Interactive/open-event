import { Component, computed, Directive, inject, input, output, ChangeDetectionStrategy } from '@angular/core'
import { Router } from '@angular/router'
import { LoadingBarComponent } from '@open-event/shared'
import { MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { BoardSearchComponent } from '@open-event/ui'
import { TranslatePipe } from '@ngx-translate/core'
import { DashboardService } from '../dashboard/dashboard.service'

@Component({
  selector: 'admin-board',
  imports: [LoadingBarComponent, MatIconButton, MatIcon, BoardSearchComponent, TranslatePipe],
  templateUrl: './board.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './board.component.scss'
})
export class BoardComponent {
  private dashboardService = inject(DashboardService)
  private url = inject(Router).url

  readonly icon = computed(() => this.dashboardService.getEntry(this.url)?.icon)
  reloading = input(false)
  title = input('')
  searchPlaceholder = input('')
  showBack = input(false)
  showReload = input(true)
  showSearch = input(true)

  searchChange = output<string>()
  reload = output<boolean>()
  back = output<boolean>()
}

@Directive({ selector: 'board-toolbar-actions, [board-toolbar-actions]', host: { class: 'contents' } })
export class BoardToolbarActions {}

@Directive({ selector: 'board-filters, [board-filters]', host: { class: 'contents' } })
export class BoardFilters {}
