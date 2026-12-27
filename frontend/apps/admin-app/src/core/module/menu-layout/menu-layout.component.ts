import { CdkDrag, CdkDragDrop, CdkDragHandle, CdkDropList } from '@angular/cdk/drag-drop'
import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatButtonToggleModule } from '@angular/material/button-toggle'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatTooltip } from '@angular/material/tooltip'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { MenuService } from '@open-event/admin'
import { MAX_MENU_TABS, MenuApp, MenuLayout, MenuLayoutItem, ModuleInfo } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { Observable } from 'rxjs'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'
import { isSame, MenuDraftGroup, moveGroup, moveItem, stepItem, toDraft, toRequest } from './menu-layout.model'

@Component({
  selector: 'admin-menu-layout',
  templateUrl: './menu-layout.component.html',
  styleUrl: './menu-layout.component.scss',
  imports: [CdkDrag, CdkDragHandle, CdkDropList, MatButton, MatIconButton, MatButtonToggleModule, MatFormFieldModule, MatIcon, MatInput, MatTooltip, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class MenuLayoutComponent {
  private service = inject(MenuService)
  private dashboardService = inject(DashboardService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private groupCounter = 0

  readonly modules = input.required<ModuleInfo[]>()

  readonly apps: MenuApp[] = ['PORTAL', 'BACKOFFICE']
  readonly maxTabs = MAX_MENU_TABS
  readonly app = signal<MenuApp>('PORTAL')
  readonly processing = signal(false)
  readonly confirmReset = signal(false)

  private layoutResource = resource({
    params: this.app,
    loader: (p) => toPromise(this.service.getLayout(p.params), p.abortSignal)
  })
  private saved = computed(() => toDraft(this.layoutResource.hasValue() ? this.layoutResource.value() : undefined))

  readonly loading = this.layoutResource.isLoading
  readonly failed = computed(() => this.layoutResource.status() === 'error')
  readonly groups = linkedSignal<MenuDraftGroup[]>(() => this.saved())
  readonly listIds = computed(() => this.groups().map((g) => g.uid))
  readonly dirty = computed(() => !isSame(this.groups(), this.saved()))
  readonly valid = computed(() => this.groups().every((g) => g.title.trim().length > 0))
  readonly tabCount = computed(
    () =>
      this.groups()
        .flatMap((g) => g.items)
        .filter((i) => i.tab).length
  )

  reload() {
    this.layoutResource.reload()
  }

  discard() {
    this.groups.set(this.saved())
  }

  label(text: string): string {
    if (this.app() === 'BACKOFFICE') return this.toLabel(text, text)
    return this.toLabel('menu.portal.' + text, text)
  }

  isInactive(item: MenuLayoutItem): boolean {
    return this.modules().some((m) => m.key === item.module && !m.enabled)
  }

  setTitle(group: MenuDraftGroup, title: string) {
    const savedTitle = this.saved().find((g) => g.uid === group.uid)?.title
    const value = savedTitle && this.label(savedTitle) === title ? savedTitle : title
    this.groups.update((groups) => groups.map((g) => (g.uid === group.uid ? { ...g, title: value } : g)))
  }

  addGroup() {
    const title = this.translate.instant('menu.group.new')
    this.groups.update((groups) => [...groups, { uid: `new-${this.groupCounter++}`, id: null, title, items: [] }])
  }

  deleteGroup(group: MenuDraftGroup) {
    if (group.items.length > 0) return
    this.groups.update((groups) => groups.filter((g) => g.uid !== group.uid))
  }

  moveGroup(from: number, to: number) {
    this.groups.update((groups) => moveGroup(groups, from, to))
  }

  stepItem(group: number, index: number, step: 1 | -1) {
    this.groups.update((groups) => stepItem(groups, group, index, step))
  }

  dropItem(event: CdkDragDrop<number>) {
    this.groups.update((groups) => moveItem(groups, event.previousContainer.data, event.previousIndex, event.container.data, event.currentIndex))
  }

  toggleVisible(item: MenuLayoutItem) {
    this.updateItem({ ...item, visible: !item.visible })
  }

  toggleTab(item: MenuLayoutItem) {
    this.updateItem({ ...item, tab: !item.tab })
  }

  save() {
    if (!this.valid()) return
    this.execute(this.service.updateLayout(this.app(), toRequest(this.groups())), 'menu.message.saved')
  }

  reset() {
    this.execute(this.service.resetLayout(this.app()), 'menu.message.reset')
  }

  private updateItem(item: MenuLayoutItem) {
    this.groups.update((groups) => groups.map((g) => ({ ...g, items: g.items.map((i) => (i.key === item.key ? item : i)) })))
  }

  private execute(request: Observable<MenuLayout>, message: string) {
    this.processing.set(true)
    request.subscribe({
      next: (layout) => {
        this.processing.set(false)
        this.confirmReset.set(false)
        this.layoutResource.set(layout)
        this.toast.success(this.translate.instant(message))
        this.dashboardService.reloadMenu()
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('menu.message.failed'))
      }
    })
  }

  private toLabel(key: string, fallback: string): string {
    const label: unknown = fallback ? this.translate.instant(key) : fallback
    return typeof label === 'string' && label !== key ? label : fallback
  }
}
