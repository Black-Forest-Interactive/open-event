import { ChangeDetectionStrategy, Component, computed, DestroyRef, effect, ElementRef, inject, resource, signal, viewChild } from '@angular/core'
import { EventMetricsDaily, EventMetricsWeekly, MetricsSource, Participant } from '@open-event/core'
import { MetricsService } from '@open-event/admin'
import { toPromise } from '@open-event/shared'
import { HotToastService } from '@ngxpert/hot-toast'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { DatePipe, DecimalPipe } from '@angular/common'
import { DateTime } from 'luxon'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { MatButtonToggleModule } from '@angular/material/button-toggle'
import { MatTableModule } from '@angular/material/table'
import { MatIconButton } from '@angular/material/button'
import { AccountDisplayNamePipe, EventRangePickerComponent, EventRangeSelection } from '@open-event/ui'
import { BoardComponent, BoardFilters, BoardToolbarActions } from '../../shared/board/board.component'

type Preset = 'today' | 'month' | 'lastmonth' | 'year' | 'custom'
type Granularity = 'day' | 'week'
type SortKey = 'total' | 'unique' | 'participants'

interface DateRange {
  start: string
  end: string
}

interface Bucket {
  date: string
  total: number
  unique: number
}

interface SourceStat {
  source: MetricsSource
  total: number
  unique: number
  pct: number
}

interface EventRow {
  id: number
  title: string
  status: string
  date: string
  total: number
  unique: number
  seats: number
  bookedSeats: number
  utilPct: number
  participants: Participant[]
  sources: SourceStat[]
}

const CHART_HEIGHT = 260
const PAD_LEFT = 40
const PAD_RIGHT = 20
const PAD_TOP = 12
const PAD_BOTTOM = 30

@Component({
  selector: 'admin-metrics',
  imports: [
    TranslatePipe,
    DatePipe,
    DecimalPipe,
    MatButton,
    MatIconButton,
    MatIcon,
    MatButtonToggleModule,
    MatTableModule,
    BoardComponent,
    BoardToolbarActions,
    BoardFilters,
    EventRangePickerComponent,
    AccountDisplayNamePipe
  ],
  templateUrl: './metrics.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './metrics.component.scss'
})
export class MetricsComponent {
  private service = inject(MetricsService)
  private toast = inject(HotToastService)
  private translateService = inject(TranslateService)
  private destroyRef = inject(DestroyRef)
  private chart = viewChild<ElementRef<HTMLElement>>('chart')

  readonly columns = ['event', 'date', 'total', 'unique', 'participants', 'utilization', 'expand']
  readonly chartHeight = CHART_HEIGHT
  readonly plot = { left: PAD_LEFT, top: PAD_TOP, bottom: CHART_HEIGHT - PAD_BOTTOM }
  readonly chartWidth = signal(800)

  readonly preset = signal<Preset>('month')
  readonly granularity = signal<Granularity>('day')
  readonly showUnique = signal(true)
  readonly hoverIndex = signal<number | null>(null)
  readonly sortKey = signal<SortKey>('total')
  readonly sortDir = signal<'asc' | 'desc'>('desc')
  readonly expanded = signal<Set<number>>(new Set())
  readonly recalculating = signal(false)
  readonly monthReference = new Date()
  readonly lastMonthReference = DateTime.now().minus({ months: 1 }).toJSDate()
  readonly selectedYear = signal(DateTime.now().year)
  private customRange = signal<DateRange | null>(null)

  private range = computed<DateRange>(() => this.computeRange(this.preset(), this.selectedYear(), this.customRange()))

  private dailyResource = resource({
    params: this.range,
    loader: (param) => toPromise(this.service.getDaily(param.params.start, param.params.end), param.abortSignal)
  })

  private weeklyResource = resource({
    params: this.range,
    loader: (param) => toPromise(this.service.getWeekly(param.params.start, param.params.end), param.abortSignal)
  })

  constructor() {
    const observer = new ResizeObserver(([entry]) => this.chartWidth.set(Math.max(240, Math.round(entry.contentRect.width))))
    effect(() => {
      const element = this.chart()?.nativeElement
      observer.disconnect()
      if (element) observer.observe(element)
    })
    this.destroyRef.onDestroy(() => observer.disconnect())
  }

  private daily = computed(() => (this.dailyResource.hasValue() ? this.dailyResource.value() : []))
  private weekly = computed(() => (this.weeklyResource.hasValue() ? this.weeklyResource.value() : []))
  readonly failed = computed(() => !!this.dailyResource.error() || !!this.weeklyResource.error())
  readonly loading = computed(() => this.dailyResource.isLoading() || this.weeklyResource.isLoading())

  readonly dateLabel = computed(() => {
    const { start, end } = this.range()
    if (start === end) return this.formatDate(start)
    return `${this.formatDate(start)} – ${this.formatDate(end)}`
  })

  private dailyBuckets = computed<Bucket[]>(() => this.aggregateBuckets(this.daily(), 1))
  private weeklyBuckets = computed<Bucket[]>(() => this.aggregateBuckets(this.weekly(), 7))
  private buckets = computed(() => (this.granularity() === 'day' ? this.dailyBuckets() : this.weeklyBuckets()))

  private chartGeometry = computed(() => {
    const buckets = this.buckets()
    const width = this.chartWidth()
    const n = buckets.length
    const half = Math.max(2, Math.ceil(Math.max(0, ...buckets.map((b) => b.total)) / 2))
    const maxV = half * 2
    const xF = (i: number) => (n <= 1 ? PAD_LEFT + (width - PAD_LEFT - PAD_RIGHT) / 2 : PAD_LEFT + (i * (width - PAD_LEFT - PAD_RIGHT)) / (n - 1))
    const yF = (v: number) => CHART_HEIGHT - PAD_BOTTOM - (v / maxV) * (CHART_HEIGHT - PAD_TOP - PAD_BOTTOM)
    const path = (value: (b: Bucket) => number) => buckets.map((b, i) => `${i ? 'L' : 'M'} ${xF(i).toFixed(1)},${yF(value(b)).toFixed(1)}`).join(' ')
    const totalPath = path((b) => b.total)
    const uniquePath = path((b) => b.unique)
    const areaPath = n > 1 ? `${totalPath} L ${xF(n - 1).toFixed(1)},${yF(0)} L ${xF(0).toFixed(1)},${yF(0)} Z` : ''
    const yTicks = [0, half, maxV].map((v) => ({ y: yF(v), ty: yF(v) + 4, value: v }))
    const step = Math.max(1, Math.ceil(n / Math.max(2, Math.floor((width - PAD_LEFT) / 70))))
    const xTicks = buckets.map((b, i) => ({ i, x: xF(i), label: this.bucketLabel(b.date) })).filter((t) => (n - 1 - t.i) % step === 0 && t.x >= PAD_LEFT)
    return { buckets, n, width, xF, yF, totalPath, uniquePath, areaPath, yTicks, xTicks }
  })

  readonly yTicks = computed(() => this.chartGeometry().yTicks)
  readonly xTicks = computed(() => this.chartGeometry().xTicks)
  readonly totalPath = computed(() => this.chartGeometry().totalPath)
  readonly uniquePath = computed(() => this.chartGeometry().uniquePath)
  readonly areaPath = computed(() => this.chartGeometry().areaPath)
  readonly singlePoint = computed(() => {
    const { buckets, n, xF, yF } = this.chartGeometry()
    return n === 1 ? { x: xF(0), totalY: yF(buckets[0].total), uniqueY: yF(buckets[0].unique) } : undefined
  })
  readonly chartEmpty = computed(() => this.buckets().every((bucket) => bucket.total === 0))

  readonly hover = computed(() => {
    const geo = this.chartGeometry()
    const i = this.hoverIndex()
    if (i == null || i < 0 || i >= geo.n) return undefined
    const b = geo.buckets[i]
    const x = geo.xF(i)
    return {
      x,
      totalY: geo.yF(b.total),
      uniqueY: geo.yF(b.unique),
      date: this.bucketFullLabel(b.date),
      total: b.total,
      unique: b.unique,
      left: Math.max(0, x > geo.width / 2 ? x - 172 : x + 12)
    }
  })

  readonly kpis = computed(() => {
    const data = this.daily()
    const totalViews = data.reduce((s, e) => s + e.metrics.reduce((s2, m) => s2 + m.totalCount, 0), 0)
    const uniqueViews = data.reduce((s, e) => s + e.metrics.reduce((s2, m) => s2 + m.uniqueCount, 0), 0)
    const eventCount = data.length
    const totalParticipants = data.reduce((s, e) => s + (e.event.registration?.participants.length ?? 0), 0)
    const totalSeats = data.reduce((s, e) => s + (e.event.registration?.registration.maxGuestAmount ?? 0), 0)
    const bookedSeats = data.reduce((s, e) => s + this.countBookedSeats(e.event.registration?.participants ?? []), 0)
    const utilization = totalSeats > 0 ? Math.round((bookedSeats / totalSeats) * 100) : 0
    const avgViews = eventCount > 0 ? totalViews / eventCount : 0
    return { totalViews, uniqueViews, totalParticipants, totalSeats, bookedSeats, utilization, avgViews, eventCount }
  })

  readonly sourcesSummary = computed<SourceStat[]>(() => {
    const data = this.daily()
    return this.aggregateSources(data.flatMap((e) => e.metrics.flatMap((m) => m.entries)))
  })

  private eventRows = computed<EventRow[]>(() =>
    this.daily().map((e) => {
      const seats = e.event.registration?.registration.maxGuestAmount ?? 0
      const participants = e.event.registration?.participants ?? []
      const bookedSeats = this.countBookedSeats(participants)
      return {
        id: e.event.event.id,
        title: e.event.event.title,
        status: e.event.event.status,
        date: e.event.event.start,
        total: e.metrics.reduce((s, m) => s + m.totalCount, 0),
        unique: e.metrics.reduce((s, m) => s + m.uniqueCount, 0),
        seats,
        bookedSeats,
        utilPct: seats > 0 ? Math.round((bookedSeats / seats) * 100) : 0,
        participants,
        sources: this.aggregateSources(e.metrics.flatMap((m) => m.entries))
      }
    })
  )

  private countBookedSeats(participants: Participant[]): number {
    return participants.filter((p) => !p.waitingList).reduce((sum, p) => sum + p.size, 0)
  }

  private aggregateSources(entries: { source: MetricsSource; totalCount: number; uniqueCount: number }[]): SourceStat[] {
    const map = new Map<MetricsSource, { total: number; unique: number }>()
    for (const entry of entries) {
      const cur = map.get(entry.source) ?? { total: 0, unique: 0 }
      cur.total += entry.totalCount
      cur.unique += entry.uniqueCount
      map.set(entry.source, cur)
    }
    const grandTotal = [...map.values()].reduce((s, v) => s + v.total, 0) || 1
    return [...map.entries()].sort(([a], [b]) => b.localeCompare(a)).map(([source, v]) => ({ source, total: v.total, unique: v.unique, pct: Math.round((v.total / grandTotal) * 100) }))
  }

  readonly sortedRows = computed(() => {
    const rows = [...this.eventRows()]
    const key = this.sortKey()
    const dir = this.sortDir() === 'asc' ? 1 : -1
    const value = (r: EventRow) => (key === 'participants' ? r.participants.length : key === 'total' ? r.total : r.unique)
    return rows.sort((a, b) => (value(a) - value(b)) * dir)
  })

  readonly eventCountLabel = computed(() => this.eventRows().length)

  private aggregateBuckets(data: (EventMetricsDaily | EventMetricsWeekly)[], days: number): Bucket[] {
    const map = new Map<string, Bucket>()
    for (const entry of data) {
      for (const m of entry.metrics) {
        const bucket = map.get(m.timestamp) ?? { date: m.timestamp, total: 0, unique: 0 }
        bucket.total += m.totalCount
        bucket.unique += m.uniqueCount
        map.set(m.timestamp, bucket)
      }
    }
    const dates = [...map.keys()].sort()
    if (dates.length === 0) return []
    const last = DateTime.fromISO(dates[dates.length - 1])
    for (let date = DateTime.fromISO(dates[0]); date < last; date = date.plus({ days })) {
      const key = date.toISODate() ?? ''
      if (!map.has(key)) map.set(key, { date: key, total: 0, unique: 0 })
    }
    return [...map.values()].sort((a, b) => a.date.localeCompare(b.date))
  }

  private computeRange(preset: Preset, year: number, custom: DateRange | null): DateRange {
    const now = DateTime.now()
    switch (preset) {
      case 'today': {
        const d = now.toISODate() ?? ''
        return { start: d, end: d }
      }
      case 'lastmonth': {
        const last = now.minus({ months: 1 })
        return { start: last.startOf('month').toISODate() ?? '', end: last.endOf('month').toISODate() ?? '' }
      }
      case 'year': {
        const y = DateTime.local(year, 1, 1)
        return { start: y.startOf('year').toISODate() ?? '', end: y.endOf('year').toISODate() ?? '' }
      }
      case 'custom':
        return custom ?? { start: now.startOf('month').toISODate() ?? '', end: now.endOf('month').toISODate() ?? '' }
      case 'month':
      default:
        return { start: now.startOf('month').toISODate() ?? '', end: now.endOf('month').toISODate() ?? '' }
    }
  }

  private formatDate(iso: string): string {
    const d = DateTime.fromISO(iso)
    return d.isValid ? d.toFormat('dd.MM.yyyy') : ''
  }

  private bucketLabel(iso: string): string {
    const d = DateTime.fromISO(iso)
    return d.isValid ? d.toFormat('dd.MM.') : ''
  }

  private bucketFullLabel(iso: string): string {
    const d = DateTime.fromISO(iso)
    if (!d.isValid) return ''
    if (this.granularity() === 'week') return `${d.toFormat('dd.MM.')} – ${d.plus({ days: 6 }).toFormat('dd.MM.yyyy')}`
    return d.toFormat('dd.MM.yyyy')
  }

  setPreset(preset: Preset) {
    this.preset.set(preset)
    this.hoverIndex.set(null)
  }

  handleCustomRange(selection: EventRangeSelection) {
    this.customRange.set({ start: selection.from.toISODate() ?? '', end: selection.to.toISODate() ?? '' })
    this.preset.set('custom')
    this.hoverIndex.set(null)
  }

  previousYear() {
    this.selectedYear.update((y) => y - 1)
    this.hoverIndex.set(null)
  }

  nextYear() {
    this.selectedYear.update((y) => y + 1)
    this.hoverIndex.set(null)
  }

  setGranularity(granularity: Granularity) {
    this.granularity.set(granularity)
    this.hoverIndex.set(null)
  }

  toggleUnique() {
    this.showUnique.set(!this.showUnique())
  }

  reset() {
    this.preset.set('month')
    this.granularity.set('day')
    this.showUnique.set(true)
    this.hoverIndex.set(null)
    this.sortKey.set('total')
    this.sortDir.set('desc')
    this.expanded.set(new Set())
    this.selectedYear.set(DateTime.now().year)
    this.customRange.set(null)
  }

  onChartMove(event: PointerEvent) {
    const geo = this.chartGeometry()
    if (geo.n === 0) return
    const x = event.clientX - (event.currentTarget as SVGSVGElement).getBoundingClientRect().left
    const i = geo.n <= 1 ? 0 : Math.round((x - PAD_LEFT) / ((geo.width - PAD_LEFT - PAD_RIGHT) / (geo.n - 1)))
    this.hoverIndex.set(Math.max(0, Math.min(geo.n - 1, i)))
  }

  onChartLeave() {
    this.hoverIndex.set(null)
  }

  setSort(key: SortKey) {
    if (this.sortKey() === key) this.sortDir.set(this.sortDir() === 'asc' ? 'desc' : 'asc')
    else {
      this.sortKey.set(key)
      this.sortDir.set('desc')
    }
  }

  ariaSort(key: SortKey): 'ascending' | 'descending' | 'none' {
    if (this.sortKey() !== key) return 'none'
    return this.sortDir() === 'asc' ? 'ascending' : 'descending'
  }

  sourceColor(source: MetricsSource): string {
    return source === 'PORTAL' ? 'var(--m-portal)' : 'var(--m-external)'
  }

  isExpanded(id: number): boolean {
    return this.expanded().has(id)
  }

  toggleExpand(id: number) {
    const next = new Set(this.expanded())
    if (next.has(id)) next.delete(id)
    else next.add(id)
    this.expanded.set(next)
  }

  reload() {
    this.dailyResource.reload()
    this.weeklyResource.reload()
  }

  recalculateWeekly() {
    if (this.recalculating()) return
    this.recalculating.set(true)
    this.service.recalculateWeekly().subscribe({
      next: () => {
        this.translateService.get('metrics.message.recalculateWeeklySuccess').subscribe((t) => this.toast.success(t))
        this.recalculating.set(false)
        this.weeklyResource.reload()
      },
      error: () => {
        this.translateService.get('metrics.message.recalculateWeeklyError').subscribe((t) => this.toast.error(t))
        this.recalculating.set(false)
      }
    })
  }
}
