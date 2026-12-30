import { ChangeDetectionStrategy, Component, inject, input, OnInit, output, signal } from '@angular/core'
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { KidsMusicInfo, KidsMusicSettings, KidsService } from '@open-event/portal'
import { toTime } from '../../song/program/program.util'

const MAX_DAYS = 14
const DEFAULT_DAYS = 3

@Component({
  selector: 'portal-kids-music-settings',
  templateUrl: './kids-music-settings.component.html',
  imports: [ReactiveFormsModule, MatButton, MatFormFieldModule, MatInput, MatSelectModule, MatSlideToggle, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsMusicSettingsComponent implements OnInit {
  private service = inject(KidsService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly music = input.required<KidsMusicInfo>()
  readonly settings = input.required<KidsMusicSettings>()
  readonly saved = output<KidsMusicInfo>()
  readonly canceled = output<void>()

  readonly days = Array.from({ length: MAX_DAYS + 1 }, (_, i) => i)
  readonly saving = signal(false)
  readonly fg = inject(FormBuilder).nonNullable.group({
    groupId: new FormControl<number | null>(null),
    automatic: false,
    sendDays: DEFAULT_DAYS,
    sendTime: ['', Validators.required]
  })

  ngOnInit() {
    const { sendDays, sendTime } = this.settings()
    this.fg.reset({ groupId: this.music().team?.id ?? null, automatic: sendDays !== null, sendDays: sendDays ?? DEFAULT_DAYS, sendTime: toTime(sendTime) })
  }

  save() {
    if (this.saving()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const { groupId, automatic, sendDays, sendTime } = this.fg.getRawValue()
    const teamId = this.music().teams.length > 0 ? groupId : this.settings().groupId
    this.saving.set(true)
    this.service.updateMusicSettings(this.music().site.id, { groupId: teamId, sendDays: automatic ? sendDays : null, sendTime }).subscribe({
      next: (music) => {
        this.saving.set(false)
        this.toast.success(this.translate.instant('worship.settings.saved'))
        this.saved.emit(music)
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }
}
