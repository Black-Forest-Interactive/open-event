import { Component, input, output, ChangeDetectionStrategy } from '@angular/core'
import { IsActiveMatchOptions, RouterLink, RouterLinkActive } from '@angular/router'
import { MatIcon } from '@angular/material/icon'
import { MatTooltip } from '@angular/material/tooltip'
import { TranslatePipe } from '@ngx-translate/core'
import { MenuGroup } from '@open-event/core'
import { NavLabelPipe } from '../nav-label.pipe'

@Component({
  selector: 'lib-app-sidenav',
  templateUrl: './app-sidenav.component.html',
  styleUrl: './app-sidenav.component.scss',
  host: { class: 'flex flex-col h-full w-full overflow-hidden', '[class.sections]': 'sections()' },
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterLink, RouterLinkActive, MatIcon, MatTooltip, TranslatePipe, NavLabelPipe]
})
export class AppSidenavComponent {
  navGroups = input<MenuGroup[]>([])
  collapsed = input<boolean>(false)
  showCollapse = input<boolean>(false)
  sections = input(false)
  badges = input<Record<string, number>>({})

  logoutClick = output<void>()
  collapseClick = output<void>()

  readonly linkActiveOptions: IsActiveMatchOptions = { paths: 'exact', queryParams: 'exact', matrixParams: 'ignored', fragment: 'ignored' }
}
