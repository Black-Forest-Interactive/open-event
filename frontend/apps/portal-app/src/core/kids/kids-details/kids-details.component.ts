import { DatePipe, Location } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { KidsDayInfo, KidsService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { DateTime } from 'luxon'
import { map } from 'rxjs'
import { KidsDayComponent } from '../kids-day/kids-day.component'

const PAST_MONTHS = 3

@Component({
  selector: 'portal-kids-details',
  templateUrl: './kids-details.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, KidsDayComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsDetailsComponent {
  private service = inject(KidsService)
  private route = inject(ActivatedRoute)
  private location = inject(Location)

  readonly today = DateTime.now().toISODate()
  readonly showPast = signal(false)
  readonly groupId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { requireSync: true })
  private dayId = toSignal(this.route.queryParamMap.pipe(map((p) => Number(p.get('day')) || undefined)))

  private groupResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getGroup(p.params), p.abortSignal)
  })
  readonly group = computed(() => (this.groupResource.hasValue() ? this.groupResource.value() : undefined))
  readonly missing = computed(() => (this.groupResource.error() as { status?: number } | undefined)?.status === 404)

  private dayResource = resource({
    params: () => (this.group()?.canRead ? { id: this.groupId(), past: this.showPast() } : undefined),
    loader: (p) => toPromise(this.service.getDays(p.params.id, this.getFrom(p.params.past)), p.abortSignal)
  })
  readonly days = computed(() => (this.dayResource.hasValue() ? this.dayResource.value() : []))
  readonly loading = computed(() => this.groupResource.isLoading() || this.dayResource.isLoading())
  readonly failed = computed(() => !!this.groupResource.error() || !!this.dayResource.error())
  readonly selected = computed(() => this.days().find((d) => d.id === this.dayId()))
  readonly shown = computed(() => this.selected() ?? this.days().find((d) => d.date >= this.today) ?? this.days().at(-1))

  goBack() {
    this.location.back()
  }

  reload() {
    this.groupResource.reload()
    this.dayResource.reload()
  }

  replace(day: KidsDayInfo) {
    this.dayResource.update((days) => days?.map((d) => (d.id === day.id ? day : d)))
  }

  remove(day: KidsDayInfo) {
    this.dayResource.update((days) => days?.filter((d) => d.id !== day.id))
  }

  private getFrom(past: boolean): string {
    return past ? DateTime.now().minus({ months: PAST_MONTHS }).toISODate() : this.today
  }
}
