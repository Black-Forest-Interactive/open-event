import { ChangeDetectionStrategy, Component, computed, inject, resource, viewChild } from '@angular/core'
import { ModuleService } from '@open-event/admin'
import { toPromise } from '@open-event/shared'
import { BoardComponent } from '../../shared/board/board.component'
import { MenuLayoutComponent } from './menu-layout/menu-layout.component'
import { ModuleListComponent } from './module-list/module-list.component'

@Component({
  selector: 'admin-module',
  templateUrl: './module.component.html',
  imports: [BoardComponent, MenuLayoutComponent, ModuleListComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ModuleComponent {
  private service = inject(ModuleService)
  private layout = viewChild.required(MenuLayoutComponent)

  private moduleResource = resource({
    loader: (p) => toPromise(this.service.getModules(), p.abortSignal)
  })

  readonly modules = computed(() => (this.moduleResource.hasValue() ? this.moduleResource.value() : []))
  readonly failed = computed(() => this.moduleResource.status() === 'error')
  readonly loading = this.moduleResource.isLoading

  reload() {
    this.moduleResource.reload()
    this.layout().reload()
  }

  reloadModules() {
    this.moduleResource.reload()
  }
}
