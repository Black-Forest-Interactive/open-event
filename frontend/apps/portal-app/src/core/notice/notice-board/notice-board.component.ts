import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'
import { NoticeCategory, NoticeKind } from '@open-event/core'
import { NoticeInfo, NoticeService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { BoardSearchComponent } from '@open-event/ui'
import { map } from 'rxjs'
import { NoticeCardComponent } from '../notice-card/notice-card.component'
import { NoticeDetailsComponent } from '../notice-details/notice-details.component'
import { filterNotices, NOTICE_CATEGORIES } from '../notice.util'

@Component({
  selector: 'portal-notice-board',
  templateUrl: './notice-board.component.html',
  imports: [RouterLink, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, BoardSearchComponent, NoticeCardComponent, NoticeDetailsComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class NoticeBoardComponent {
  private service = inject(NoticeService)
  private router = inject(Router)
  private route = inject(ActivatedRoute)

  readonly own = this.route.snapshot.data['own'] === true
  readonly categories = NOTICE_CATEGORIES
  readonly kinds: { key: NoticeKind; icon: string }[] = [
    { key: 'SEARCH', icon: 'search' },
    { key: 'OFFER', icon: 'volunteer_activism' }
  ]

  private param = toSignal(this.route.queryParamMap.pipe(map((p) => Number(p.get('notice')))))
  private noticeResource = resource({
    loader: (p) => toPromise(this.own ? this.service.getOwnNotices() : this.service.getNotices(), p.abortSignal)
  })
  private accessResource = resource({
    loader: (p) => toPromise(this.service.getAccess(), p.abortSignal)
  })

  readonly query = signal('')
  readonly kind = signal<NoticeKind | undefined>(this.route.snapshot.queryParamMap.get('kind') as NoticeKind | undefined)
  readonly category = signal<NoticeCategory | undefined>(undefined)
  readonly siteId = signal<number | undefined>(undefined)
  readonly loading = this.noticeResource.isLoading
  readonly failed = computed(() => !!this.noticeResource.error())
  readonly notices = computed(() => (this.noticeResource.hasValue() ? this.noticeResource.value() : []))
  readonly access = computed(() => (this.accessResource.hasValue() ? this.accessResource.value() : undefined))
  readonly sites = computed(() => this.access()?.sites ?? [])
  readonly entries = computed(() => filterNotices(this.notices(), this.query(), this.own ? undefined : this.kind(), this.category(), this.siteId()))
  readonly selected = computed(() => this.notices().find((n) => n.id === this.param()))

  selectKind(kind?: NoticeKind) {
    if (this.own) this.router.navigate(['/notice'], { queryParams: { kind } }).then()
    else this.kind.set(kind)
  }

  reload() {
    this.noticeResource.reload()
    this.accessResource.reload()
  }

  replace(notice: NoticeInfo) {
    this.noticeResource.update((notices) => notices?.map((n) => (n.id === notice.id ? notice : n)))
    this.reload()
  }

  removed(notice: NoticeInfo) {
    this.noticeResource.update((notices) => notices?.filter((n) => n.id !== notice.id))
    this.close()
  }

  close() {
    this.router.navigate([], { relativeTo: this.route, queryParams: { notice: null }, replaceUrl: true }).then()
  }
}
