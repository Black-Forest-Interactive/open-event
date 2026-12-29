import { ChangeDetectionStrategy, Component, input, output } from '@angular/core'
import { DatePipe } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { AccountDisplayNamePipe } from '@open-event/ui'
import { TeamEntry } from '../team-board.service'

@Component({
  selector: 'portal-team-card',
  templateUrl: './team-card.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIcon, TranslatePipe, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class TeamCardComponent {
  readonly entry = input.required<TeamEntry>()
  readonly processing = input(false)
  readonly requested = output<void>()
  readonly withdrawn = output<void>()
}
