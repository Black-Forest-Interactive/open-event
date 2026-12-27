import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatSlideToggle, MatSlideToggleChange } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { ModuleService } from '@open-event/admin'
import { ModuleInfo } from '@open-event/core'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'

@Component({
  selector: 'admin-module-list',
  templateUrl: './module-list.component.html',
  imports: [MatButton, MatSlideToggle, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ModuleListComponent {
  private service = inject(ModuleService)
  private dashboardService = inject(DashboardService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly modules = input.required<ModuleInfo[]>()
  readonly loading = input(false)
  readonly failed = input(false)
  readonly changed = output<void>()

  readonly processing = signal(false)
  readonly confirming = signal<string | undefined>(undefined)

  toggle(module: ModuleInfo, change: MatSlideToggleChange) {
    change.source.checked = module.enabled
    if (module.enabled) this.confirming.set(module.key)
    else this.setEnabled(module, true)
  }

  setEnabled(module: ModuleInfo, enabled: boolean) {
    this.processing.set(true)
    this.service.setEnabled(module.key, enabled).subscribe({
      next: () => {
        this.processing.set(false)
        this.confirming.set(undefined)
        this.toast.success(this.translate.instant(enabled ? 'module.message.enabled' : 'module.message.disabled', { name: this.translate.instant('module.name.' + module.key) }))
        this.dashboardService.reloadMenu()
        this.changed.emit()
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('module.message.failed'))
      }
    })
  }
}
