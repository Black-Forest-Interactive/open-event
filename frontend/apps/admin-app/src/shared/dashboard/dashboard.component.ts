import { Component, computed, inject, ChangeDetectionStrategy } from '@angular/core'
import { AppLayoutComponent } from '@open-event/ui'
import { TranslatePipe } from '@ngx-translate/core'
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu'
import { MatIcon } from '@angular/material/icon'
import { MatDivider } from '@angular/material/divider'
import { RouterLink, RouterLinkActive } from '@angular/router'
import { AppService } from '../app.service'
import { DashboardService } from './dashboard.service'
import { OpenTaskService } from '../open-task.service'
import { NewsletterStateService } from '../newsletter-state.service'
import { NewsletterStatusButtonComponent } from '../newsletter-status-button/newsletter-status-button.component'

@Component({
  selector: 'admin-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
  imports: [AppLayoutComponent, TranslatePipe, MatMenu, MatMenuItem, MatMenuTrigger, MatIcon, MatDivider, RouterLink, RouterLinkActive, NewsletterStatusButtonComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class DashboardComponent {
  private appService = inject(AppService)
  private dashboardService = inject(DashboardService)
  readonly newsletterState = inject(NewsletterStateService)

  info = this.appService.info
  title = this.dashboardService.title
  navGroups = this.dashboardService.navGroups
  tabs = this.dashboardService.tabs
  menuFailed = this.dashboardService.menuFailed

  private openTaskService = inject(OpenTaskService)

  badges = computed(() => ({ '/account': this.openTaskService.newAccounts() }))

  reloadMenu() {
    this.dashboardService.reloadMenu()
  }

  logout() {
    this.appService.logout()
  }
}
