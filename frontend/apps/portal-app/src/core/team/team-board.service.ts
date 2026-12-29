import { computed, inject, Injectable, linkedSignal, resource, signal } from '@angular/core'
import { MemberJoinRequest } from '@open-event/core'
import { GroupSearchEntry, GroupSearchRequest, GroupService } from '@open-event/portal'
import { AuthService, toPromise } from '@open-event/shared'
import { Observable, tap } from 'rxjs'
import { Roles } from '../../shared/roles'
import { getTeamState, TeamState } from './team-state.util'

const PAGE_SIZE = 50

export interface TeamEntry {
  data: GroupSearchEntry
  state: TeamState
}

interface SearchResult {
  entries: GroupSearchEntry[]
  total: number
}

@Injectable({ providedIn: 'root' })
export class TeamBoardService {
  private service = inject(GroupService)
  private authService = inject(AuthService)

  private query = signal('')
  private size = signal(PAGE_SIZE)
  private requests = signal<Record<string, boolean>>({})
  readonly ownOnly = signal(false)

  private searchResource = resource({
    params: () => ({ request: new GroupSearchRequest(this.query(), ['TEAM', 'KIDS'], [], [], [], [], this.ownOnly(), false), size: this.size() }),
    loader: (p) => toPromise(this.service.search(p.params.request, 0, p.params.size), p.abortSignal)
  })
  private ownResource = resource({ loader: (p) => toPromise(this.service.getOwnGroups(), p.abortSignal) })

  private siteResource = resource({ loader: (p) => toPromise(this.service.getSites(), p.abortSignal) })

  private result = linkedSignal<SearchResult | undefined, SearchResult>({
    source: () => {
      if (!this.searchResource.hasValue()) return undefined
      const page = this.searchResource.value().result
      return { entries: page.content, total: page.totalSize }
    },
    computation: (value, previous) => value ?? previous?.value ?? { entries: [], total: 0 }
  })
  private withdrawn = computed(() => (this.ownOnly() ? this.result().entries.filter((e) => !e.member && this.requests()[e.id] === false) : []))

  readonly reloading = this.searchResource.isLoading
  readonly error = this.searchResource.error
  readonly entries = computed<TeamEntry[]>(() =>
    this.result()
      .entries.filter((e) => !this.withdrawn().includes(e))
      .map((data) => ({ data, state: getTeamState(data, this.requests()[data.id]) }))
  )
  readonly totalSize = computed(() => this.result().total - this.withdrawn().length)
  readonly hasMoreElements = computed(() => this.result().entries.length < this.result().total)
  readonly ownAmount = computed(() => (this.ownResource.hasValue() ? this.ownResource.value().filter((info) => info.group.type !== 'HOME').length : undefined))

  readonly canCreate = computed(() => this.authService.hasRole(Roles.GROUP_READ) || (this.siteResource.hasValue() && this.siteResource.value().length > 0))

  open() {
    this.setQuery('')
    this.requests.set({})
    this.reload()
  }

  setQuery(value: string) {
    this.query.set(value.trim())
    this.size.set(PAGE_SIZE)
  }

  showOwn(value: boolean) {
    this.ownOnly.set(value)
    this.size.set(PAGE_SIZE)
  }

  loadMore() {
    this.size.update((v) => v + PAGE_SIZE)
  }

  reload() {
    this.searchResource.reload()
    this.ownResource.reload()
  }

  request(id: string): Observable<unknown> {
    return this.service.join(Number(id), new MemberJoinRequest('', false, false, false)).pipe(tap(() => this.update(id, true)))
  }

  withdraw(id: string): Observable<unknown> {
    return this.service.leave(Number(id)).pipe(tap(() => this.update(id, false)))
  }

  private update(id: string, requested: boolean) {
    this.requests.update((v) => ({ ...v, [id]: requested }))
    this.ownResource.reload()
  }
}
