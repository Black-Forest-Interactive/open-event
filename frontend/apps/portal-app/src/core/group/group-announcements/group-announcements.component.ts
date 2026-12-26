import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { FormsModule } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AnnouncementChangeRequest, GroupAnnouncementInfo, GroupService } from '@open-event/portal'
import { ConfirmDialogComponent, LoadingBarComponent, Page, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, AvatarComponent } from '@open-event/ui'

const PAGE_SIZE = 5

@Component({
  selector: 'portal-group-announcements',
  templateUrl: './group-announcements.component.html',
  imports: [DatePipe, FormsModule, MatButton, MatIconButton, MatFormField, MatLabel, MatIcon, MatInput, TranslatePipe, LoadingBarComponent, AccountDisplayNamePipe, AvatarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupAnnouncementsComponent {
  private service = inject(GroupService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  groupId = input.required<number>()
  canWrite = input(false)

  readonly subject = signal('')
  readonly content = signal('')
  readonly saving = signal(false)
  private size = signal(PAGE_SIZE)

  private criteria = computed(() => ({ groupId: this.groupId(), size: this.size() }))
  private announcementResource = resource({
    params: this.criteria,
    loader: (p) => toPromise(this.service.getAnnouncements(p.params.groupId, 0, p.params.size), p.abortSignal)
  })
  private page = linkedSignal<Page<GroupAnnouncementInfo> | undefined, Page<GroupAnnouncementInfo> | undefined>({
    source: () => (this.announcementResource.hasValue() ? this.announcementResource.value() : undefined),
    computation: (value, previous) => value ?? previous?.value
  })

  readonly announcements = computed(() => this.page()?.content ?? [])
  readonly hasMore = computed(() => this.announcements().length < (this.page()?.totalSize ?? 0))
  readonly loading = this.announcementResource.isLoading
  readonly error = this.announcementResource.error

  loadMore() {
    this.size.update((v) => v + PAGE_SIZE)
  }

  send() {
    if (this.saving() || !this.subject().trim()) return
    this.saving.set(true)
    this.service.addAnnouncement(this.groupId(), new AnnouncementChangeRequest(this.subject().trim(), this.content().trim())).subscribe({
      next: () => {
        this.subject.set('')
        this.content.set('')
        this.finish('group.message.announcementAdded')
      },
      error: () => this.handleError()
    })
  }

  remove(announcement: GroupAnnouncementInfo) {
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'group.dialog.announcement.title', text: 'group.dialog.announcement.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return
        this.saving.set(true)
        this.service.removeAnnouncement(this.groupId(), announcement.id).subscribe({
          next: () => this.finish('group.message.announcementRemoved'),
          error: () => this.handleError()
        })
      })
  }

  private finish(messageKey: string) {
    this.saving.set(false)
    this.translate.get(messageKey).subscribe((msg) => this.toast.success(msg))
    this.announcementResource.reload()
  }

  private handleError() {
    this.saving.set(false)
    this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
  }
}
