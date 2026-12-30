import { DatePipe } from '@angular/common'
import { HttpErrorResponse } from '@angular/common/http'
import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, output, signal } from '@angular/core'
import { MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SongInfo, SongService } from '@open-event/portal'
import { ConfirmDialogComponent } from '@open-event/shared'
import { GroupReferencesComponent } from '../../group/group-references/group-references.component'
import { toSongSource } from '../../group/group-references/reference-source.util'
import { SongFormComponent } from '../song-form/song-form.component'

@Component({
  selector: 'portal-song-details',
  templateUrl: './song-details.component.html',
  imports: [DatePipe, MatIconButton, MatIcon, TranslatePipe, GroupReferencesComponent, SongFormComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SongDetailsComponent {
  private service = inject(SongService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  song = input.required<SongInfo>()
  siteName = input('')
  suggestions = input<string[]>([])
  changed = output<SongInfo>()
  linksChanged = output<void>()
  removed = output<SongInfo>()

  private songId = computed(() => this.song().id)
  readonly editing = linkedSignal({ source: this.songId, computation: () => false })
  readonly deleting = signal(false)
  readonly source = computed(() => toSongSource(this.service, this.songId()))
  readonly facts = computed(() => {
    const { key, meter, tempo, duration } = this.song()
    return [
      { label: 'song.key', value: key },
      { label: 'song.meter', value: meter },
      { label: 'song.tempo', value: tempo ? `${tempo} BPM` : null },
      { label: 'song.duration', value: duration ? this.translate.instant('program.minutes', { count: duration }) : null },
      { label: 'song.site', value: this.siteName() }
    ].filter((f) => f.value)
  })

  saved(song: SongInfo) {
    this.editing.set(false)
    this.changed.emit(song)
  }

  remove() {
    const song = this.song()
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'song.dialog.delete.title', text: 'song.dialog.delete.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (!result || this.deleting()) return
        this.deleting.set(true)
        this.service.deleteSong(song.id).subscribe({
          next: () => {
            this.deleting.set(false)
            this.toast.success(this.translate.instant('song.message.deleted'))
            this.removed.emit(song)
          },
          error: (error: HttpErrorResponse) => {
            this.deleting.set(false)
            this.toast.error(this.translate.instant(error.status === 400 ? 'song.message.used' : 'action.error'))
          }
        })
      })
  }
}
