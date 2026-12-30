import { ChangeDetectionStrategy, Component, computed, inject, input, output, signal } from '@angular/core'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { AppointmentAnswer, GroupAppointmentInfo, GroupAppointmentService } from '@open-event/portal'
import { AccountDisplayNamePipe } from '@open-event/ui'
import { getChanges, getLineupPeople, getSelection, LineupSelection } from '../group-lineup.util'

const ANSWER_ICONS: Record<AppointmentAnswer, string> = { OPEN: 'schedule', YES: 'check', MAYBE: 'help', NO: 'close' }

@Component({
  selector: 'portal-group-lineup',
  templateUrl: './group-lineup.component.html',
  imports: [MatButton, MatIcon, TranslatePipe, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupLineupComponent {
  private service = inject(GroupAppointmentService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly appointment = input.required<GroupAppointmentInfo>()
  readonly changed = output<GroupAppointmentInfo>()
  readonly failed = output<void>()

  readonly icons = ANSWER_ICONS
  readonly editing = signal(false)
  readonly saving = signal(false)
  readonly selection = signal<LineupSelection>({})
  readonly people = computed(() => getLineupPeople(this.appointment()))
  readonly changes = computed(() => getChanges(getSelection(this.appointment()), this.selection()))

  edit() {
    this.selection.set(getSelection(this.appointment()))
    this.editing.set(true)
  }

  close() {
    this.editing.set(false)
  }

  isSelected(accountId: number, taskId: number): boolean {
    return (this.selection()[accountId] ?? []).includes(taskId)
  }

  toggle(accountId: number, taskId: number) {
    this.selection.update((selection) => {
      const ids = selection[accountId] ?? []
      return { ...selection, [accountId]: ids.includes(taskId) ? ids.filter((id) => id !== taskId) : [...ids, taskId] }
    })
  }

  save() {
    if (this.saving()) return
    this.saving.set(true)
    const { groupId, id } = this.appointment()
    this.service.assign(groupId, id, this.changes()).subscribe({
      next: (result) => {
        this.saving.set(false)
        this.editing.set(false)
        this.toast.success(this.translate.instant('appointment.lineup.saved'))
        this.changed.emit(result)
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
        this.failed.emit()
      }
    })
  }
}
