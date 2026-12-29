import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { MemberJoinRequest } from '@open-event/core'
import { GroupInfo, GroupService } from '@open-event/portal'
import { getGroupScope } from '../group-scope.util'

@Component({
  selector: 'portal-group-join',
  templateUrl: './group-join.component.html',
  imports: [MatButton, MatFormField, MatLabel, MatIcon, MatInput, MatSlideToggle, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupJoinComponent {
  private service = inject(GroupService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  info = input.required<GroupInfo>()
  changed = output<void>()

  readonly requested = computed(() => this.info().membership?.status === 'REQUESTED')
  readonly scope = computed(() => getGroupScope(this.info().group.type))
  readonly note = signal('')
  readonly sharePhone = signal(false)
  readonly shareEmail = signal(false)
  readonly shareBirthday = signal(false)
  readonly submitting = signal(false)

  join() {
    this.submitting.set(true)
    this.service.join(this.info().group.id, new MemberJoinRequest(this.note().trim(), this.sharePhone(), this.shareEmail(), this.shareBirthday())).subscribe({
      next: () => this.finish('group.message.requested'),
      error: () => this.fail()
    })
  }

  withdraw() {
    this.submitting.set(true)
    this.service.leave(this.info().group.id).subscribe({
      next: () => this.finish('group.message.withdrawn'),
      error: () => this.fail()
    })
  }

  private finish(key: string) {
    this.submitting.set(false)
    this.translate.get(key).subscribe((msg) => this.toast.success(msg))
    this.changed.emit()
  }

  private fail() {
    this.submitting.set(false)
    this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
  }
}
