import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'
import { SongInfo, SongService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { BoardSearchComponent } from '@open-event/ui'
import { map } from 'rxjs'
import { GroupReferencesComponent } from '../../group/group-references/group-references.component'
import { toFolderSource } from '../../group/group-references/reference-source.util'
import { SongDetailsComponent } from '../song-details/song-details.component'
import { SongFormComponent } from '../song-form/song-form.component'
import { filterSongs, getTags, hasTag } from '../song.util'

const NEW = 'new'
const MAX_TAGS = 12

@Component({
  selector: 'portal-song-board',
  templateUrl: './song-board.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, BoardSearchComponent, GroupReferencesComponent, SongDetailsComponent, SongFormComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SongBoardComponent {
  private service = inject(SongService)
  private router = inject(Router)
  private route = inject(ActivatedRoute)

  private param = toSignal(this.route.queryParamMap.pipe(map((p) => p.get('song'))))
  private songResource = resource({
    loader: (p) => toPromise(this.service.getSongs(), p.abortSignal)
  })
  private siteResource = resource({
    loader: (p) => toPromise(this.service.getSites(), p.abortSignal)
  })

  readonly query = signal('')
  readonly songs = computed(() => (this.songResource.hasValue() ? this.songResource.value() : []))
  readonly sites = computed(() => (this.siteResource.hasValue() ? this.siteResource.value() : []))
  readonly managedSites = computed(() => this.sites().filter((s) => s.canManage))
  readonly folders = computed(
    () =>
      this.sites()
        .filter((site) => site.canManage || site.folders.length > 0)
        .map((site) => ({ site, source: toFolderSource(this.service, site.id) })),
    { equal: (a, b) => a.length === b.length && a.every((folder, i) => folder.site.id === b[i].site.id && folder.site.canManage === b[i].site.canManage) }
  )
  readonly loading = computed(() => this.songResource.isLoading() || this.siteResource.isLoading())
  readonly failed = computed(() => !!this.songResource.error() || !!this.siteResource.error())
  readonly tags = computed(() => getTags(this.songs()))
  readonly tag = linkedSignal<string[], string | undefined>({
    source: this.tags,
    computation: (tags, previous) => (previous?.value && hasTag(tags, previous.value) ? previous.value : undefined)
  })
  readonly visibleTags = computed(() => this.tags().slice(0, MAX_TAGS))
  readonly entries = computed(() => filterSongs(this.songs(), this.query(), this.tag()))
  readonly creating = computed(() => this.param() === NEW && this.managedSites().length > 0)
  readonly selected = computed(() => this.songs().find((s) => s.id === Number(this.param())))
  readonly shown = computed(() => this.selected() ?? this.entries().at(0))
  readonly focused = computed(() => this.creating() || !!this.selected())

  getSiteName(song: SongInfo): string {
    return this.sites().length > 1 ? (this.sites().find((s) => s.id === song.siteId)?.name ?? '') : ''
  }

  created(song: SongInfo) {
    this.replace(song)
    this.open(song.id)
  }

  replace(song: SongInfo) {
    this.songResource.update((songs) => [...(songs ?? []).filter((s) => s.id !== song.id), song])
    this.reload()
  }

  removed(song: SongInfo) {
    this.songResource.update((songs) => songs?.filter((s) => s.id !== song.id))
    this.close()
  }

  close() {
    this.open(null)
  }

  reload() {
    this.songResource.reload()
    this.siteResource.reload()
  }

  private open(id: number | null) {
    this.router.navigate([], { relativeTo: this.route, queryParams: { song: id }, replaceUrl: true }).then()
  }
}
