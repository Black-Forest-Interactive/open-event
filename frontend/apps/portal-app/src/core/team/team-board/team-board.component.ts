import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core'
import { RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Observable } from 'rxjs'
import { LoadingBarComponent, restoreScrollOnBack } from '@open-event/shared'
import { BoardSearchComponent } from '@open-event/ui'
import { TeamBoardService } from '../team-board.service'
import { TeamCardComponent } from '../team-card/team-card.component'

@Component({
  selector: 'portal-team-board',
  templateUrl: './team-board.component.html',
  imports: [RouterLink, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, BoardSearchComponent, TeamCardComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class TeamBoardComponent {
  protected service = inject(TeamBoardService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly processing = signal(false)

  constructor() {
    this.service.open()
    restoreScrollOnBack(computed(() => !this.service.reloading() && this.service.entries().length > 0))
  }

  request(id: string) {
    this.run(this.service.request(id), 'group.message.requested')
  }

  withdraw(id: string) {
    this.run(this.service.withdraw(id), 'group.message.withdrawn')
  }

  private run(action: Observable<unknown>, message: string) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: () => {
        this.processing.set(false)
        this.toast.success(this.translate.instant(message))
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('action.error'))
        this.service.reload()
      }
    })
  }
}
