import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core'
import { BreakpointObserver } from '@angular/cdk/layout'
import { toSignal } from '@angular/core/rxjs-interop'
import { Router, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatButtonToggle, MatButtonToggleGroup } from '@angular/material/button-toggle'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { map } from 'rxjs'
import { Area } from '@open-event/core'
import { DAY_TIMES, DAYS_OF_WEEK, GroupSearchEntry } from '@open-event/portal'
import { LoadingBarComponent, restoreScrollOnBack } from '@open-event/shared'
import { AreaMapComponent, BoardSearchComponent } from '@open-event/ui'
import { GroupBoardService } from '../group-board.service'
import { GroupCardComponent } from '../group-card/group-card.component'

@Component({
  selector: 'portal-group-board',
  templateUrl: './group-board.component.html',
  imports: [RouterLink, MatButton, MatIconButton, MatButtonToggleGroup, MatButtonToggle, MatIcon, TranslatePipe, LoadingBarComponent, BoardSearchComponent, GroupCardComponent, AreaMapComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupBoardComponent {
  protected service = inject(GroupBoardService)
  private router = inject(Router)

  readonly days = DAYS_OF_WEEK
  readonly dayTimes = DAY_TIMES
  readonly dayTimeIcons = { MORNING: 'wb_sunny', AFTERNOON: 'wb_twilight', EVENING: 'dark_mode' }

  readonly wide = toSignal(
    inject(BreakpointObserver)
      .observe('(min-width: 1280px)')
      .pipe(map((s) => s.matches)),
    { initialValue: true }
  )
  readonly view = signal<'list' | 'map'>('list')
  readonly showList = computed(() => this.wide() || this.view() === 'list')
  readonly showMap = computed(() => this.wide() || this.view() === 'map')

  readonly areas = computed<Area[]>(() => {
    const areas = new Map<number, Area>()
    this.service.entries().forEach((e) => areas.set(e.areaId, { id: e.areaId, name: e.areaName, lat: e.lat, lon: e.lon, radius: e.areaRadius }))
    return [...areas.values()]
  })
  readonly selectedArea = signal<number | undefined>(undefined)
  readonly selectedEntries = computed(() => this.service.entries().filter((e) => e.areaId === this.selectedArea()))

  constructor() {
    this.service.setQuery('')
    this.service.reload()
    restoreScrollOnBack(computed(() => !this.service.reloading() && this.service.entries().length > 0))
  }

  pick(entry: GroupSearchEntry) {
    if (this.wide()) this.selectedArea.set(entry.areaId)
    else this.router.navigate(['/group/details', entry.id]).then()
  }
}
