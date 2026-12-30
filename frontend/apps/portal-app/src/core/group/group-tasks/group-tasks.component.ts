import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, output, resource, signal } from '@angular/core'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Responsibility } from '@open-event/core'
import { GroupAppointmentService, GroupTaskInfo, ResponsibilityService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'

const MAX_OPTIONS = 200
const MAX_NEEDED = 99

@Component({
  selector: 'portal-group-tasks',
  templateUrl: './group-tasks.component.html',
  imports: [MatButton, MatIconButton, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupTasksComponent {
  private service = inject(GroupAppointmentService)
  private responsibilityService = inject(ResponsibilityService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly groupId = input.required<number>()
  readonly changed = output<void>()

  private taskResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getTasks(p.params), p.abortSignal)
  })
  readonly editing = signal(false)
  private optionResource = resource({
    params: () => this.editing() || undefined,
    loader: (p) => toPromise(this.responsibilityService.getResponsibilities(0, MAX_OPTIONS), p.abortSignal)
  })

  readonly max = MAX_NEEDED
  readonly saving = signal(false)
  readonly loading = this.taskResource.isLoading
  readonly failed = computed(() => !!this.taskResource.error())
  private saved = computed(() => (this.taskResource.hasValue() ? this.taskResource.value() : []))
  readonly tasks = linkedSignal<GroupTaskInfo[]>(() => this.saved())
  readonly loaded = computed(() => this.optionResource.hasValue())
  readonly options = computed(() => {
    const used = this.tasks().map((task) => task.responsibility.id)
    return (this.optionResource.hasValue() ? this.optionResource.value().content : []).filter((option) => !used.includes(option.id))
  })

  edit() {
    this.editing.set(true)
  }

  close() {
    this.tasks.set(this.saved())
    this.editing.set(false)
  }

  add(responsibility: Responsibility) {
    this.tasks.update((tasks) => [...tasks, { responsibility, needed: 1 }])
  }

  remove(id: number) {
    this.tasks.update((tasks) => tasks.filter((task) => task.responsibility.id !== id))
  }

  change(id: number, step: number) {
    this.tasks.update((tasks) => tasks.map((task) => (task.responsibility.id === id ? { ...task, needed: Math.min(MAX_NEEDED, Math.max(1, task.needed + step)) } : task)))
  }

  save() {
    if (this.saving()) return
    this.saving.set(true)
    const tasks = this.tasks().map((task) => ({ responsibilityId: task.responsibility.id, needed: task.needed }))
    this.service.setTasks(this.groupId(), tasks).subscribe({
      next: (result) => {
        this.saving.set(false)
        this.taskResource.set(result)
        this.editing.set(false)
        this.toast.success(this.translate.instant('team.task.saved'))
        this.changed.emit()
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }
}
