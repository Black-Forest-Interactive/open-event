import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output, signal } from '@angular/core'
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { RouterLink } from '@angular/router'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { NoticeInfo, NoticeService } from '@open-event/portal'
import { ConfirmDialogComponent } from '@open-event/shared'
import { AvatarComponent } from '@open-event/ui'
import { Observable } from 'rxjs'
import { NoticePriceComponent } from '../notice-price/notice-price.component'
import { getCategoryIcon, getDaysLeft } from '../notice.util'

type Mode = 'message' | 'report'

const MAX_LENGTH: Record<Mode, number> = { message: 2000, report: 255 }

@Component({
  selector: 'portal-notice-details',
  templateUrl: './notice-details.component.html',
  imports: [DatePipe, ReactiveFormsModule, RouterLink, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, AvatarComponent, NoticePriceComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class NoticeDetailsComponent {
  private service = inject(NoticeService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  notice = input.required<NoticeInfo>()
  canContact = input(false)
  changed = output<NoticeInfo>()
  removed = output<NoticeInfo>()
  closed = output<void>()

  readonly mode = signal<Mode | undefined>(undefined)
  readonly processing = signal(false)
  readonly text = new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.pattern(/\S/)] })
  readonly icon = computed(() => getCategoryIcon(this.notice().category))
  readonly daysLeft = computed(() => getDaysLeft(this.notice().expires))
  readonly maxLength = computed(() => MAX_LENGTH[this.mode() ?? 'message'])
  readonly published = computed(() => this.notice().status === 'PUBLISHED')
  readonly done = computed(() => this.notice().status === 'DONE')
  readonly phoneLink = computed(() => `tel:${this.notice().phone.replace(/[^\d+]/g, '')}`)

  private noticeId = computed(() => this.notice().id)

  constructor() {
    effect(() => {
      this.noticeId()
      this.open(undefined)
    })
  }

  open(mode?: Mode) {
    this.text.reset()
    this.mode.set(mode)
  }

  submit() {
    const mode = this.mode()
    if (!mode) return
    if (this.text.invalid) {
      this.text.markAsTouched()
      return
    }
    const id = this.notice().id
    const value = this.text.value.trim()
    this.run(mode === 'message' ? this.service.sendMessage(id, value) : this.service.report(id, value), `notice.message.${mode}`, () => this.open(undefined))
  }

  setDone(done: boolean) {
    this.run(this.service.setDone(this.notice().id, done), done ? 'notice.message.done' : 'notice.message.active', (notice) => this.changed.emit(notice))
  }

  remove() {
    const id = this.notice().id
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'notice.delete.title', text: 'notice.delete.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (result) this.run(this.service.deleteNotice(id), 'notice.message.deleted', (notice) => this.removed.emit(notice))
      })
  }

  private run(action: Observable<NoticeInfo>, messageKey: string, next: (notice: NoticeInfo) => void) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: (notice) => {
        this.processing.set(false)
        this.toast.success(this.translate.instant(messageKey))
        next(notice)
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }
}
