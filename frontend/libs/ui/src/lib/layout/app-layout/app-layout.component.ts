import { Component, computed, effect, inject, input, output, signal, viewChild, ChangeDetectionStrategy } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { NavigationEnd, Router, RouterOutlet } from '@angular/router'
import { BreakpointObserver } from '@angular/cdk/layout'
import { filter } from 'rxjs'
import { MatSidenav, MatSidenavContainer, MatSidenavContent } from '@angular/material/sidenav'
import { MatButton } from '@angular/material/button'
import { TranslatePipe } from '@ngx-translate/core'
import { MenuEntry, MenuGroup } from '@open-event/core'
import { AppToolbarComponent } from '../app-toolbar/app-toolbar.component'
import { AppSidenavComponent } from '../app-sidenav/app-sidenav.component'
import { AppFooterComponent } from '../app-footer/app-footer.component'
import { AppTabsComponent } from '../app-tabs/app-tabs.component'

@Component({
  selector: 'lib-app-layout',
  templateUrl: './app-layout.component.html',
  styleUrl: './app-layout.component.scss',
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [RouterOutlet, MatButton, TranslatePipe, MatSidenavContainer, MatSidenav, MatSidenavContent, AppToolbarComponent, AppSidenavComponent, AppFooterComponent, AppTabsComponent]
})
export class AppLayoutComponent {
  navGroups = input<MenuGroup[]>([])
  tabs = input<MenuEntry[]>([])
  sections = input(false)
  badges = input<Record<string, number>>({})
  menuFailed = input(false)
  menuRetry = output<void>()
  title = input<string>('')
  version = input<string>('')
  footerInfo = input<string>('')
  logoutClick = output<void>()
  private sidenav = viewChild<MatSidenav>('sidenav')
  readonly sidenavCollapsed = signal(false)
  readonly sidenavOpen = signal(true)
  readonly sidenavMode = computed<'over' | 'side'>(() => (this.isHandset() ? 'over' : 'side'))
  readonly sidenavWidth = computed(() => (this.showTabs() ? '100%' : this.sidenavCollapsed() ? '64px' : this.sections() ? '258px' : '232px'))
  private readonly breakpointObserver = inject(BreakpointObserver)
  private readonly router = inject(Router)
  private readonly breakpointResult = toSignal(this.breakpointObserver.observe('(max-width: 767.98px)'))
  readonly isHandset = computed(() => this.breakpointResult()?.matches ?? false)
  readonly showTabs = computed(() => this.isHandset() && this.tabs().length > 0)
  readonly showMenuToggle = computed(() => this.isHandset() && !this.showTabs())
  private readonly navigationEnd = toSignal(this.router.events.pipe(filter((e) => e instanceof NavigationEnd)))

  constructor() {
    effect(() => {
      if (this.isHandset()) {
        this.sidenavCollapsed.set(false)
        this.sidenavOpen.set(false)
      } else {
        this.sidenavOpen.set(true)
      }
    })
    effect(() => {
      this.navigationEnd()
      if (this.isHandset()) this.sidenavOpen.set(false)
    })
  }

  toggleSidenav() {
    this.sidenavOpen.update((v) => !v)
  }

  toggleCollapse() {
    this.sidenavCollapsed.update((v) => !v)
  }
}
