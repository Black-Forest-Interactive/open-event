import { computed, effect, inject, Injectable, resource } from '@angular/core'
import { Title } from '@angular/platform-browser'
import { MenuService, SettingsService } from '@open-event/admin'
import { MenuEntry, MenuGroup } from '@open-event/core'
import { toPromise } from '@open-event/shared'

const START: MenuEntry = { key: 'start', url: '/', text: 'start.title', icon: 'home', active: true }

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

  readonly menuFailed = computed(() => this.menuResource.status() === 'error')
  readonly navGroups = computed<MenuGroup[]>(() => {
    const groups = this.menu()?.groups ?? []
    return groups.length > 0 ? [{ title: '', items: [START] }, ...groups] : []
  })
  readonly tabs = computed(() => this.menu()?.tabs ?? [])
  readonly empty = computed(() => this.menu()?.groups.length === 0)

  private titleResource = resource({
    loader: (param) => toPromise(this.settingsService.getTitle(), param.abortSignal)
  })

  title = computed(() => (this.titleResource.hasValue() ? this.titleResource.value().text : undefined) ?? 'Backoffice')

  constructor() {
    effect(() => this.pageTitle.setTitle(this.title()))
  }

  getEntry(url: string): MenuEntry | undefined {
    const path = url.split(/[?#]/)[0]
    return this.navGroups()
      .flatMap((group) => group.items)
      .find((item) => path === item.url || (item.url !== '/' && path.startsWith(item.url + '/')))
  }

  reloadMenu() {
    this.menuResource.reload()
  }
}
