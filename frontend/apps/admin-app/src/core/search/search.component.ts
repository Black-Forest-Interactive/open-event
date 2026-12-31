import { Component, computed, inject, OnDestroy, OnInit, resource, ChangeDetectionStrategy } from '@angular/core'
import { MatIconModule } from '@angular/material/icon'
import { MatButtonModule } from '@angular/material/button'
import { TranslatePipe } from '@ngx-translate/core'
import { Subject, switchMap, takeUntil, timer } from 'rxjs'
import { SearchService } from '@open-event/admin'
import { SearchOperatorInfo, SearchOperatorStats } from '@open-event/core'
import { MatProgressBarModule } from '@angular/material/progress-bar'
import { BoardComponent } from '../../shared/board/board.component'
import { toPromise } from '@open-event/shared'

@Component({
  selector: 'admin-search',
  imports: [MatButtonModule, MatIconModule, MatProgressBarModule, TranslatePipe, BoardComponent],
  templateUrl: './search.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './search.component.scss'
})
export class SearchComponent implements OnInit, OnDestroy {
  private service = inject(SearchService)

  private searchResource = resource({
    loader: (param) => {
      return toPromise(this.service.getAllInfo(), param.abortSignal)
    }
  })

  entries = computed(() => (this.searchResource.hasValue() ? this.searchResource.value() : []))
  reloading = this.searchResource.isLoading

  private unsub = new Subject<void>()

  ngOnInit(): void {
    timer(0, 2000)
      .pipe(
        takeUntil(this.unsub),
        switchMap(async () => this.searchResource.reload())
      )
      .subscribe()
  }

  ngOnDestroy(): void {
    this.unsub.next()
    this.unsub.complete()
  }

  setup(info: SearchOperatorInfo) {
    this.service.setup(info.key).subscribe()
  }

  getStatusIcon(status: string): string {
    switch (status) {
      case 'IDLE':
        return 'pause_circle'

      case 'UNKNOWN':
        return 'help_outline'

      case 'CREATE_INDEX':
        return 'construction'

      case 'INITIAL_LOAD':
        return 'sync'

      case 'READY':
        return 'check_circle'

      default:
        return 'info'
    }
  }

  calculateProgress(stats: SearchOperatorStats): number {
    if (stats.total === 0) {
      return 0
    }
    return ((stats.successful + stats.failed) / stats.total) * 100
  }
}
