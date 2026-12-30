import { Clipboard } from '@angular/cdk/clipboard'
import { DatePipe, Location } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { KidsMusicInfo, KidsService, SongService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, AvatarComponent, BoardSearchComponent } from '@open-event/ui'
import { map } from 'rxjs'
import { move } from '../../group/group-references/reference-section.util'
import { SongUsageComponent } from '../../song/song-usage/song-usage.component'
import { KidsMusicSettingsComponent } from '../kids-music-settings/kids-music-settings.component'
import { getSuggestions, toSongUsage } from '../kids-music.util'

const MAX_SUGGESTIONS = 6

@Component({
  selector: 'portal-kids-music',
  templateUrl: './kids-music.component.html',
  imports: [
    DatePipe,
    RouterLink,
    MatButton,
    MatIconButton,
    MatIcon,
    TranslatePipe,
    LoadingBarComponent,
    AccountDisplayNamePipe,
    AvatarComponent,
    BoardSearchComponent,
    SongUsageComponent,
    KidsMusicSettingsComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsMusicComponent {
  private service = inject(KidsService)
  private songService = inject(SongService)
  private route = inject(ActivatedRoute)
  private location = inject(Location)
  private clipboard = inject(Clipboard)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  private siteId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('siteId')))), { requireSync: true })
  private musicResource = resource({
    params: this.siteId,
    loader: (p) => toPromise(this.service.getMusic(p.params), p.abortSignal)
  })
  readonly music = computed(() => (this.musicResource.hasValue() ? this.musicResource.value() : undefined))
  private canSelectSongs = computed(() => !!this.music()?.canSelectSongs)
  private songResource = resource({
    params: () => this.canSelectSongs() || undefined,
    loader: (p) => toPromise(this.songService.getSongs(), p.abortSignal)
  })
  private date = signal<string | undefined>(undefined)

  readonly query = signal('')
  readonly saving = signal(false)
  readonly settingsOpen = signal(false)
  readonly loading = computed(() => this.musicResource.isLoading() || this.songResource.isLoading())
  readonly failed = computed(() => !!this.musicResource.error())
  readonly songsFailed = computed(() => !!this.songResource.error())
  readonly day = computed(() => this.music()?.days.find((d) => d.date === this.date()) ?? this.music()?.days.at(0))
  readonly usage = computed(() => toSongUsage(this.music()?.usage ?? []))
  readonly suggestions = computed(() => {
    const music = this.music()
    const day = this.day()
    return music && day && this.songResource.hasValue() ? getSuggestions(this.songResource.value(), music, day, this.query()).slice(0, MAX_SUGGESTIONS) : []
  })

  goBack() {
    this.location.back()
  }

  select(date: string) {
    this.date.set(date)
  }

  add(id: number) {
    this.setSongs([...this.getSongIds(), id])
  }

  remove(id: number) {
    this.setSongs(this.getSongIds().filter((songId) => songId !== id))
  }

  move(index: number, offset: number) {
    this.setSongs(move(this.getSongIds(), index, offset))
  }

  updated(music: KidsMusicInfo) {
    this.musicResource.set(music)
    this.settingsOpen.set(false)
  }

  send() {
    const day = this.day()
    if (this.saving() || !day) return
    this.saving.set(true)
    this.service.sendMusicMail(this.siteId(), day.date).subscribe({
      next: ({ amount }) => {
        this.saving.set(false)
        this.toast.success(this.translate.instant(amount === 1 ? 'group.mail.sentOne' : 'group.mail.sent', { count: amount }))
      },
      error: () => this.fail()
    })
  }

  copy() {
    const copied = this.clipboard.copy(this.day()?.text ?? '')
    if (copied) this.toast.success(this.translate.instant('kids.music.copied'))
    else this.toast.error(this.translate.instant('action.error'))
  }

  reload() {
    this.musicResource.reload()
    if (this.canSelectSongs()) this.songResource.reload()
  }

  private getSongIds(): number[] {
    return this.day()?.songs.map((song) => song.id) ?? []
  }

  private setSongs(songIds: number[]) {
    const day = this.day()
    if (this.saving() || !day) return
    this.date.set(day.date)
    this.saving.set(true)
    this.service.setMusicSongs(this.siteId(), day.date, songIds).subscribe({
      next: (music) => {
        this.saving.set(false)
        this.musicResource.set(music)
      },
      error: () => {
        this.fail()
        this.reload()
      }
    })
  }

  private fail() {
    this.saving.set(false)
    this.toast.error(this.translate.instant('action.error'))
  }
}
