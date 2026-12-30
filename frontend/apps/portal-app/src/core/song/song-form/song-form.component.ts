import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal, untracked } from '@angular/core'
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatChipInputEvent, MatChipsModule } from '@angular/material/chips'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SongChangeRequest, SongInfo, SongService, SongSiteInfo } from '@open-event/portal'
import { hasTag } from '../song.util'

const MAX_TAGS = 20
const MAX_SUGGESTIONS = 12
const MAX_TEMPO = 400
const MAX_DURATION = 99

@Component({
  selector: 'portal-song-form',
  templateUrl: './song-form.component.html',
  imports: [ReactiveFormsModule, MatButton, MatChipsModule, MatFormFieldModule, MatIcon, MatInput, MatSelectModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SongFormComponent {
  private service = inject(SongService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  song = input<SongInfo>()
  sites = input<SongSiteInfo[]>([])
  suggestions = input<string[]>([])
  saved = output<SongInfo>()
  canceled = output<void>()

  readonly fg = inject(FormBuilder).nonNullable.group({
    siteId: [0],
    title: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    author: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    key: ['', [Validators.maxLength(255)]],
    meter: ['', [Validators.maxLength(255)]],
    tempo: new FormControl<number | null>(null, [Validators.min(1), Validators.max(MAX_TEMPO), Validators.pattern(/^\d+$/)]),
    duration: new FormControl<number | null>(null, [Validators.min(1), Validators.max(MAX_DURATION), Validators.pattern(/^\d+$/)])
  })
  readonly saving = signal(false)
  readonly tags = signal<string[]>([])
  readonly otherTags = computed(() => (this.tags().length < MAX_TAGS ? this.suggestions().filter((t) => !hasTag(this.tags(), t)) : []).slice(0, MAX_SUGGESTIONS))

  private songId = computed(() => this.song()?.id)

  constructor() {
    effect(() => {
      this.songId()
      const song = untracked(this.song)
      this.fg.reset({
        siteId: untracked(this.sites).at(0)?.id ?? 0,
        title: song?.title ?? '',
        author: song?.author ?? '',
        key: song?.key ?? '',
        meter: song?.meter ?? '',
        tempo: song?.tempo ?? null,
        duration: song?.duration ?? null
      })
      this.tags.set(song?.tags ?? [])
    })
  }

  enterTag(event: MatChipInputEvent) {
    this.addTag(event.value)
    event.chipInput.clear()
  }

  addTag(value: string) {
    const name = value.trim()
    if (!name || this.tags().length >= MAX_TAGS || hasTag(this.tags(), name)) return
    const known = this.suggestions().find((t) => t.toLowerCase() === name.toLowerCase())
    this.tags.update((tags) => [...tags, known ?? name])
  }

  removeTag(name: string) {
    this.tags.update((tags) => tags.filter((t) => t !== name))
  }

  save() {
    if (this.saving()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const { siteId, title, author, key, meter, tempo, duration } = this.fg.getRawValue()
    const request: SongChangeRequest = { title: title.trim(), author: author.trim(), key: key.trim() || null, meter: meter.trim() || null, tempo, duration, tags: this.tags() }
    const id = this.songId()
    this.saving.set(true)
    const saved$ = id ? this.service.updateSong(id, request) : this.service.createSong(siteId, request)
    saved$.subscribe({
      next: (song) => {
        this.saving.set(false)
        this.toast.success(this.translate.instant('song.message.saved'))
        this.saved.emit(song)
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }
}
