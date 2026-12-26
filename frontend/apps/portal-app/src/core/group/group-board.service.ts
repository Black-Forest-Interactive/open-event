import { computed, inject, Injectable, linkedSignal, resource, signal } from '@angular/core'
import { Property } from '@open-event/core'
import { AudienceService, DayOfWeek, DayTime, GroupPropertyFilter, GroupSearchEntry, GroupSearchRequest, GroupService, PropertyService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'

const PAGE_SIZE = 50
const MAX_FILTER_OPTIONS = 100

@Injectable({ providedIn: 'root' })
export class GroupBoardService {
  private service = inject(GroupService)
  private audienceService = inject(AudienceService)
  private propertyService = inject(PropertyService)

  private query = signal('')
  private size = signal(PAGE_SIZE)
  readonly days = signal<DayOfWeek[]>([])
  readonly dayTimes = signal<DayTime[]>([])
  readonly selectedAudiences = signal<string[]>([])
  readonly selectedProperties = signal<number[]>([])
  readonly ownOnly = signal(false)
  readonly openOnly = signal(false)

  private criteria = computed(() => ({
    request: new GroupSearchRequest(
      this.query(),
      ['HOME'],
      this.days(),
      this.dayTimes(),
      this.selectedAudiences(),
      this.selectedProperties().map((id) => new GroupPropertyFilter(id, 'true')),
      this.ownOnly(),
      this.openOnly()
    ),
    size: this.size()
  }))

  private searchResource = resource({
    params: this.criteria,
    loader: (p) => toPromise(this.service.search(p.params.request, 0, p.params.size), p.abortSignal)
  })
  private audienceResource = resource({ loader: (p) => toPromise(this.audienceService.getAudiences(0, MAX_FILTER_OPTIONS), p.abortSignal) })
  private propertyResource = resource({ loader: (p) => toPromise(this.propertyService.getProperties(0, MAX_FILTER_OPTIONS), p.abortSignal) })

  private result = linkedSignal<{ entries: GroupSearchEntry[]; total: number } | undefined, { entries: GroupSearchEntry[]; total: number }>({
    source: () => {
      if (!this.searchResource.hasValue()) return undefined
      const page = this.searchResource.value().result
      return { entries: page.content, total: page.totalSize }
    },
    computation: (value, previous) => value ?? previous?.value ?? { entries: [], total: 0 }
  })

  readonly reloading = this.searchResource.isLoading
  readonly error = this.searchResource.error
  readonly entries = computed(() => this.result().entries)
  readonly totalSize = computed(() => this.result().total)
  readonly hasMoreElements = computed(() => this.entries().length < this.totalSize())
  readonly audiences = computed(() => (this.audienceResource.hasValue() ? this.audienceResource.value().content : []))
  readonly properties = computed<Property[]>(() => (this.propertyResource.hasValue() ? this.propertyResource.value().content : []))
  readonly booleanProperties = computed(() => this.properties().filter((p) => p.type === 'BOOLEAN'))

  setQuery(value: string) {
    this.query.set(value.trim())
    this.size.set(PAGE_SIZE)
  }

  toggleDay(day: DayOfWeek) {
    this.days.update((v) => toggle(v, day))
  }

  toggleDayTime(dayTime: DayTime) {
    this.dayTimes.update((v) => toggle(v, dayTime))
  }

  toggleAudience(name: string) {
    this.selectedAudiences.update((v) => toggle(v, name))
  }

  toggleProperty(id: number) {
    this.selectedProperties.update((v) => toggle(v, id))
  }

  toggleOwn() {
    this.ownOnly.update((v) => !v)
  }

  toggleOpen() {
    this.openOnly.update((v) => !v)
  }

  resetFilter() {
    this.days.set([])
    this.dayTimes.set([])
    this.selectedAudiences.set([])
    this.selectedProperties.set([])
    this.ownOnly.set(false)
    this.openOnly.set(false)
  }

  loadMore() {
    this.size.update((v) => v + PAGE_SIZE)
  }

  reload() {
    this.searchResource.reload()
  }
}

function toggle<T>(values: T[], value: T): T[] {
  return values.includes(value) ? values.filter((v) => v !== value) : [...values, value]
}
