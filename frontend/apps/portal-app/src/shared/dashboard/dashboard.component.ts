import { Component, inject, ChangeDetectionStrategy } from '@angular/core'
import { AppLayoutComponent } from '@open-event/ui'
import { TranslatePipe } from '@ngx-translate/core'
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu'
import { MatIcon } from '@angular/material/icon'
import { MatDivider } from '@angular/material/divider'
import { RouterLink, RouterLinkActive } from '@angular/router'
import { ActivityButtonComponent } from '../../core/activity/activity-button/activity-button.component'
import { AppService } from '../app.service'
import { DashboardService } from './dashboard.service'
// eslint-disable-next-line @nx/enforce-module-boundaries -- workspace package.json is the single source of the app version
import packageJson from '../../../../../package.json'

@Component({
  selector: 'portal-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
  imports: [AppLayoutComponent, TranslatePipe, MatMenu, MatMenuItem, MatMenuTrigger, MatIcon, MatDivider, RouterLink, RouterLinkActive, ActivityButtonComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class DashboardComponent {
  version = 'V ' + packageJson.version
  private appService = inject(AppService)
  info = this.appService.info
  private dashboardService = inject(DashboardService)
  title = this.dashboardService.title
  navGroups = this.dashboardService.navGroups
  tabs = this.dashboardService.tabs
  menuFailed = this.dashboardService.menuFailed

  reloadMenu() {
    this.dashboardService.reloadMenu()
  }

  logout() {
    this.appService.logout()
  }
}
