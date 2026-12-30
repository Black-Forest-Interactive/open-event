import { HttpResponse } from '@angular/common/http'
import { DatePipe, Location, NgTemplateOutlet } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { ProgramItemChangeRequest, SongInfo, SongService, WorshipInfo, WorshipItemInfo, WorshipService } from '@open-event/portal'
import { download, LoadingBarComponent, toPromise } from '@open-event/shared'
import { BoardSearchComponent } from '@open-event/ui'
import { map, Observable } from 'rxjs'
import { move } from '../../group/group-references/reference-section.util'
import { WorshipMailComponent } from '../../worship/worship-mail/worship-mail.component'
import { filterSongs } from '../song.util'
import { ProgramItemFormComponent } from './program-item-form/program-item-form.component'
import { getPreparation, getProgram, toDuration, toTime } from './program.util'

const MAX_SONGS = 8
const POINTS = ['welcome', 'prayer', 'reading', 'sermon', 'blessing']

@Component({
  selector: 'portal-program',
  templateUrl: './program.component.html',
  imports: [DatePipe, NgTemplateOutlet, RouterLink, MatButton, MatIconButton, MatIcon, TranslatePipe, LoadingBarComponent, BoardSearchComponent, ProgramItemFormComponent, WorshipMailComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ProgramComponent {
  private service = inject(WorshipService)
  private songService = inject(SongService)
  private route = inject(ActivatedRoute)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  private id = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { requireSync: true })
  private programResource = resource({
    params: this.id,
    loader: (p) => toPromise(this.service.getService(p.params), p.abortSignal)
  })
  readonly program = computed(() => (this.programResource.hasValue() ? this.programResource.value() : undefined))
  readonly canSelectSongs = computed(() => !!this.program()?.canSelectSongs)
  private songResource = resource({
    params: () => this.canSelectSongs() || undefined,
    loader: (p) => toPromise(this.songService.getSongs(), p.abortSignal)
  })

  readonly points = POINTS
  readonly toTime = toTime
  readonly toDuration = toDuration
  readonly query = signal('')
  readonly saving = signal(false)
  readonly sorting = signal(false)
  readonly adding = signal(false)
  readonly editingId = signal<number | undefined>(undefined)
  readonly loading = computed(() => this.programResource.isLoading() || this.songResource.isLoading())
  readonly failed = computed(() => !!this.programResource.error())
  readonly songsFailed = computed(() => !!this.songResource.error())
  readonly preparation = computed(() => getPreparation(this.program()?.items ?? []))
  readonly facts = computed(() => {
    const program = this.program()
    if (!program) return []
    const facts = [
      { label: this.translate.instant('worship.theme'), value: program.theme },
      { label: this.translate.instant('worship.special'), value: program.special },
      { label: this.translate.instant('worship.offering'), value: program.offering },
      { label: this.translate.instant('worship.teams'), value: program.teams.map((t) => t.title).join(', ') }
    ]
    return [...facts.filter((f) => f.value), ...program.people.map((p) => ({ label: p.task, value: p.name }))]
  })
  readonly items = computed(() => getProgram(this.program()?.items ?? []))
  readonly songCount = computed(() => this.items().filter((i) => i.song).length)
  private siteSongs = computed(() => (this.songResource.hasValue() ? this.songResource.value() : []).filter((s) => s.siteId === this.program()?.siteId))
  private foundSongs = computed(() => filterSongs(this.siteSongs(), this.query()))
  readonly songs = computed(() => this.foundSongs().slice(0, MAX_SONGS))
  readonly moreSongs = computed(() => this.foundSongs().length - this.songs().length)
  readonly songsReady = computed(() => this.songResource.hasValue())

  goBack() {
    this.location.back()
  }

  reload() {
    this.programResource.reload()
    if (this.canSelectSongs()) this.songResource.reload()
  }

  exportExcel() {
    this.export(this.service.getExcel(this.id()))
  }

  exportPdf() {
    this.export(this.service.getPdf(this.id()))
  }

  private export(file: Observable<HttpResponse<Blob>>) {
    if (this.saving()) return
    this.saving.set(true)
    file.subscribe({
      next: (response) => {
        this.saving.set(false)
        download(response)
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }

  setProgram(program: WorshipInfo) {
    this.programResource.set(program)
  }

  isUsed(song: SongInfo): boolean {
    return this.items().some((i) => i.song?.id === song.id)
  }

  canChange(item: WorshipItemInfo): boolean {
    const program = this.program()
    return !!program && (program.canManage || (program.canEditSongs && !!item.song))
  }

  getDetails(item: WorshipItemInfo): string {
    const { author, meter, tempo } = item.song ?? {}
    return [author, meter, tempo ? `${tempo} BPM` : null].filter((v) => v).join(' · ')
  }

  addSong(song: SongInfo) {
    const personId =
      this.items()
        .filter((i) => i.song)
        .at(-1)?.personId ?? null
    this.add({ ...this.createRequest(''), songId: song.id, personId })
  }

  addPoint(name: string) {
    this.add(this.createRequest(this.translate.instant('program.point.' + name)))
  }

  add(request: ProgramItemChangeRequest) {
    this.run(this.service.addItem(this.id(), request), 'program.message.added')
  }

  update(item: WorshipItemInfo, request: ProgramItemChangeRequest) {
    this.run(this.service.updateItem(this.id(), item.id, request), 'program.message.saved')
  }

  remove(item: WorshipItemInfo) {
    this.run(this.service.removeItem(this.id(), item.id), 'program.message.removed')
  }

  moveItem(index: number, offset: number) {
    const ids = move(
      this.items().map((i) => i.id),
      index,
      offset
    )
    this.run(this.service.sortItems(this.id(), ids))
  }

  startSorting() {
    this.editingId.set(undefined)
    this.sorting.set(true)
  }

  private createRequest(title: string): ProgramItemChangeRequest {
    return { songId: null, title, key: null, start: null, minutes: null, personId: null, who: '', note: '', technique: '' }
  }

  private run(action: Observable<WorshipInfo>, message?: string) {
    if (this.saving()) return
    this.saving.set(true)
    action.subscribe({
      next: (program) => {
        this.saving.set(false)
        this.programResource.set(program)
        if (!message) return
        this.editingId.set(undefined)
        this.adding.set(false)
        this.toast.success(this.translate.instant(message))
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
        this.programResource.reload()
      }
    })
  }
}
