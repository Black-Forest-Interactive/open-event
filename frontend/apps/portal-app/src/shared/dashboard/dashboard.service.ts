import { computed, effect, inject, Injectable, resource } from '@angular/core'
import { toObservable } from '@angular/core/rxjs-interop'
import { Title } from '@angular/platform-browser'
import { firstValueFrom, filter } from 'rxjs'
import { MenuService, SettingsService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'

@Injectable({
  providedIn: 'root'
})
export class DashboardService {
  private settingsService = inject(SettingsService)
  private menuService = inject(MenuService)
  private pageTitle = inject(Title)

  private menuResource = resource({
    loader: (param) => toPromise(this.menuService.getMenu(), param.abortSignal)
  })
  private menu = computed(() => (this.menuResource.hasValue() ? this.menuResource.value() : undefined))
  private menuSettled$ = toObservable(computed(() => !!this.menu() || this.menuResource.status() === 'error'))

  readonly menuFailed = computed(() => this.menuResource.status() === 'error')
  readonly navGroups = computed(() => this.menu()?.groups ?? [])
  readonly tabs = computed(() => this.menu()?.tabs ?? [])
  readonly startUrl = computed(() => {
    const menu = this.menu()
    return menu ? (menu.groups[0]?.items[0]?.url ?? '/forbidden') : undefined
  })

  private titleResource = resource({
    loader: (param) => toPromise(this.settingsService.getTitle(), param.abortSignal)
  })

  title = computed(() => (this.titleResource.hasValue() ? this.titleResource.value().text : undefined) ?? '')

  constructor() {
    effect(() => this.pageTitle.setTitle(this.title()))
  }

  reloadMenu() {
    this.menuResource.reload()
  }

  isModuleActive(key: string): boolean {
    return this.menu()?.modules.includes(key) ?? true
  }

  async waitForMenu(): Promise<void> {
    await firstValueFrom(this.menuSettled$.pipe(filter((settled) => settled)))
  }
}
