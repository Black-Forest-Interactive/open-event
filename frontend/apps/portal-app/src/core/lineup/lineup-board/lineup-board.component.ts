import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, ElementRef, inject, resource, signal, viewChild } from '@angular/core'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatMenuModule } from '@angular/material/menu'
import { TranslatePipe } from '@ngx-translate/core'
import { GroupAppointmentInfo, GroupLineupService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, AvatarComponent, EventDateTileComponent } from '@open-event/ui'
import { GroupAppointmentCardComponent } from '../../group/group-appointment-card/group-appointment-card.component'
import { getProgress } from '../../group/group-appointment.util'
import { getEntries, getStaffing, replaceAppointment } from '../lineup.util'

const NEXT_REHEARSALS = 3

@Component({
  selector: 'portal-lineup-board',
  templateUrl: './lineup-board.component.html',
  imports: [
    DatePipe,
    RouterLink,
    MatButton,
    MatIcon,
    MatMenuModule,
    TranslatePipe,
    LoadingBarComponent,
    AccountDisplayNamePipe,
    AvatarComponent,
    EventDateTileComponent,
    GroupAppointmentCardComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class LineupBoardComponent {
  private service = inject(GroupLineupService)

  private detail = viewChild<ElementRef<HTMLElement>>('detail')
  private lineupResource = resource({ loader: (p) => toPromise(this.service.getLineups(), p.abortSignal) })
  private selectedId = signal<number | undefined>(undefined)

  readonly loading = this.lineupResource.isLoading
  readonly failed = computed(() => !!this.lineupResource.error())
  readonly teams = computed(() => (this.lineupResource.hasValue() ? this.lineupResource.value() : []))
  readonly managed = computed(() => this.teams().filter((team) => team.canManage))
  readonly memberCount = computed(() => this.teams().reduce((sum, team) => sum + team.memberCount, 0))
  readonly services = computed(() =>
    getEntries(this.teams(), 'SERVICE').map((entry) => {
      const staffing = getStaffing(entry.appointment)
      return { ...entry, staffing, progress: staffing ? getProgress(staffing.count, staffing.needed) : 0 }
    })
  )
  readonly rehearsals = computed(() => getEntries(this.teams(), 'REHEARSAL').slice(0, NEXT_REHEARSALS))
  readonly selected = computed(() => this.services().find((entry) => entry.appointment.id === this.selectedId()) ?? this.services()[0])

  select(id: number) {
    this.selectedId.set(id)
    setTimeout(() => this.detail()?.nativeElement.scrollIntoView({ behavior: 'smooth', block: 'nearest' }))
  }

  replace(appointment: GroupAppointmentInfo) {
    this.lineupResource.update((teams) => teams && replaceAppointment(teams, appointment))
  }

  reload() {
    this.lineupResource.reload()
  }
}
