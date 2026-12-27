import { ChangeDetectionStrategy, Component, input, output } from '@angular/core'
import { IsActiveMatchOptions, RouterLink, RouterLinkActive } from '@angular/router'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { MenuEntry } from '@open-event/core'

@Component({
  selector: 'lib-app-tabs',
  templateUrl: './app-tabs.component.html',
  styleUrl: './app-tabs.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterLink, RouterLinkActive, MatIcon, TranslatePipe]
})
export class AppTabsComponent {
  items = input.required<MenuEntry[]>()
  menuOpen = input(false)

  menuClick = output<void>()

  readonly linkActiveOptions: IsActiveMatchOptions = { paths: 'exact', queryParams: 'ignored', matrixParams: 'ignored', fragment: 'ignored' }
}
