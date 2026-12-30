import { Location } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { SongService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { DateTime } from 'luxon'
import { SongUsageComponent } from '../song-usage/song-usage.component'

const PERIODS = [6, 12]

@Component({
  selector: 'portal-song-statistic',
  templateUrl: './song-statistic.component.html',
  imports: [MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, SongUsageComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SongStatisticComponent {
  private service = inject(SongService)
  private location = inject(Location)

  private songResource = resource({ loader: (p) => toPromise(this.service.getSongs(), p.abortSignal) })
  private siteResource = resource({ loader: (p) => toPromise(this.service.getSites(), p.abortSignal) })
  readonly months = signal(PERIODS[0])
  private usageResource = resource({
    params: this.months,
    loader: (p) => toPromise(this.service.getUsage(DateTime.now().minus({ months: p.params }).toISODate()), p.abortSignal)
  })

  readonly periods = PERIODS
  readonly siteId = signal<number | undefined>(undefined)
  readonly sites = computed(() => (this.siteResource.hasValue() ? this.siteResource.value() : []))
  readonly loading = computed(() => this.songResource.isLoading() || this.siteResource.isLoading() || this.usageResource.isLoading())
  readonly failed = computed(() => !!this.songResource.error() || !!this.siteResource.error() || !!this.usageResource.error())
  readonly songs = computed(() => {
    if (!this.songResource.hasValue() || !this.usageResource.hasValue()) return undefined
    const counts = new Map(this.usageResource.value().map((usage) => [usage.songId, usage.count]))
    const siteId = this.siteId()
    return this.songResource
      .value()
      .filter((song) => !siteId || song.siteId === siteId)
      .map((song) => ({ id: song.id, title: song.title, lastSung: song.lastSung, count: counts.get(song.id) ?? 0 }))
  })

  goBack() {
    this.location.back()
  }

  reload() {
    this.songResource.reload()
    this.siteResource.reload()
    this.usageResource.reload()
  }
}
