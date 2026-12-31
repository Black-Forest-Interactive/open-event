import { ChangeDetectionStrategy, Component, computed, inject, resource } from '@angular/core'
import { DecimalPipe } from '@angular/common'
import { MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatTooltip } from '@angular/material/tooltip'
import { TranslatePipe } from '@ngx-translate/core'
import { CacheService } from '@open-event/admin'
import { CacheInfo } from '@open-event/core'
import { toPromise } from '@open-event/shared'
import { BoardComponent } from '../../shared/board/board.component'

@Component({
  selector: 'admin-cache',
  templateUrl: './cache.component.html',
  imports: [DecimalPipe, MatIconButton, MatIcon, MatTooltip, TranslatePipe, BoardComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class CacheComponent {
  private service = inject(CacheService)
  private cacheResource = resource({ loader: ({ abortSignal }) => toPromise(this.service.getAllCaches(), abortSignal) })

  readonly entries = computed(() => (this.cacheResource.hasValue() ? this.cacheResource.value() : []))
  readonly reloading = this.cacheResource.isLoading
  readonly failed = computed(() => !!this.cacheResource.error())

  getRate(info: CacheInfo): string {
    const total = info.hitCount + info.missCount
    return total > 0 ? `${Math.round((info.hitCount / total) * 100)} %` : '–'
  }

  reset(info: CacheInfo) {
    this.service.resetCache(info.key).subscribe(() => this.reload())
  }

  reload() {
    this.cacheResource.reload()
  }
}
