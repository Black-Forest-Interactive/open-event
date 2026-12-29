import { Component, computed, input, ChangeDetectionStrategy } from '@angular/core'
import { EventInfo } from '@open-event/core'
import { DatePipe } from '@angular/common'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { getAdmissionTime } from '../event-tickets/event-tickets.util'

@Component({
  selector: 'portal-event-fact-row',
  templateUrl: './event-fact-row.component.html',
  styleUrl: './event-fact-row.component.scss',
  imports: [DatePipe, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventFactRowComponent {
  info = input.required<EventInfo>()

  readonly start = computed(() => this.info().event.start)
  readonly finish = computed(() => this.info().event.finish)
  readonly hasLocation = computed(() => this.info().event.hasLocation)
  readonly location = computed(() => this.info().location)

  readonly admission = computed(() => {
    const { event, registration } = this.info()
    return registration?.registration.ticketsEnabled ? getAdmissionTime(event, registration.ticketSettings ?? undefined) : undefined
  })

  readonly durationMinutes = computed(() => {
    const start = new Date(this.start()).getTime()
    const finish = new Date(this.finish()).getTime()
    return Math.max(0, Math.round((finish - start) / 60000))
  })
}
