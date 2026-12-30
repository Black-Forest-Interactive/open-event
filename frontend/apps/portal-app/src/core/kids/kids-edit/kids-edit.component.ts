import { Location } from '@angular/common'
import { HttpErrorResponse } from '@angular/common/http'
import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal, untracked } from '@angular/core'
import { toSignal } from '@angular/core/rxjs-interop'
import { AbstractControl, FormBuilder, FormControl, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { GroupService, KidsGroupInfo, KidsService, ResponsibilityService, RoomService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { catchError, map, Observable, of, throwError } from 'rxjs'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'
import { move } from '../../group/group-references/reference-section.util'

const MAX_AGE = 99
const MAX_TASKS = 200

@Component({
  selector: 'portal-kids-edit',
  templateUrl: './kids-edit.component.html',
  imports: [ReactiveFormsModule, RouterLink, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatSelectModule, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsEditComponent {
  private service = inject(KidsService)
  private groupService = inject(GroupService)
  private roomService = inject(RoomService)
  private responsibilityService = inject(ResponsibilityService)
  private dashboardService = inject(DashboardService)
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly saving = signal(false)
  readonly ready = signal(false)
  readonly groupId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')))), { requireSync: true })

  readonly fg = inject(FormBuilder).group(
    {
      minAge: new FormControl<number | null>(null, [Validators.required, Validators.min(0), Validators.max(MAX_AGE), Validators.pattern(/^\d+$/)]),
      maxAge: new FormControl<number | null>(null, [Validators.required, Validators.min(0), Validators.max(MAX_AGE), Validators.pattern(/^\d+$/)]),
      roomId: new FormControl<number | null>(null)
    },
    { validators: validAge }
  )

  private dataResource = resource({
    params: this.groupId,
    loader: (p) => this.load(p.params, p.abortSignal)
  })
  readonly data = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))
  readonly loading = this.dataResource.isLoading
  private taskIds = signal<number[]>([])
  readonly tasks = computed(() => this.taskIds().flatMap((id) => this.data()?.tasks.find((t) => t.id === id) ?? []))
  readonly otherTasks = computed(() => (this.data()?.tasks ?? []).filter((t) => !this.taskIds().includes(t.id)))

  constructor() {
    effect(() => {
      const data = this.data()
      if (!data || untracked(this.ready) || !data.info.canManageMembers || data.info.group.type !== 'KIDS') return
      if (data.kids) {
        this.fg.patchValue({ minAge: data.kids.minAge, maxAge: data.kids.maxAge, roomId: data.kids.room?.id ?? null })
        this.taskIds.set(data.kids.responsibilities.map((r) => r.id))
      }
      this.ready.set(true)
    })
  }

  goBack() {
    this.location.back()
  }

  addTask(id: number) {
    this.taskIds.update((ids) => [...ids, id])
  }

  removeTask(id: number) {
    this.taskIds.update((ids) => ids.filter((i) => i !== id))
  }

  moveTask(index: number, offset: number) {
    this.taskIds.update((ids) => move(ids, index, offset))
  }

  save() {
    if (this.saving()) return
    const { minAge, maxAge, roomId } = this.fg.getRawValue()
    if (this.fg.invalid || minAge === null || maxAge === null) {
      this.fg.markAllAsTouched()
      this.toast.error(this.translate.instant('group.message.invalid'))
      return
    }
    this.saving.set(true)
    this.service.updateGroup(this.groupId(), { minAge, maxAge, roomId, responsibilityIds: this.tasks().map((t) => t.id) }).subscribe({
      next: () => {
        this.toast.success(this.translate.instant('kids.message.saved'))
        this.dashboardService.reloadMenu()
        this.router.navigate(['/kids/details', this.groupId()], { replaceUrl: true }).then()
      },
      error: () => {
        this.saving.set(false)
        this.toast.error(this.translate.instant('action.error'))
      }
    })
  }

  private async load(groupId: number, signal: AbortSignal) {
    await this.dashboardService.waitForMenu()
    const [info, kids, tasks, rooms] = await Promise.all([
      toPromise(this.groupService.getGroup(groupId), signal),
      toPromise(this.findKidsGroup(groupId), signal),
      toPromise(this.responsibilityService.getResponsibilities(0, MAX_TASKS), signal),
      this.dashboardService.isModuleActive('site') ? toPromise(this.roomService.getRooms(), signal) : []
    ])
    const options = rooms.filter((r) => r.siteId === info.site?.id).map((r) => ({ id: r.id, name: r.name }))
    const current = kids?.room
    return { info, kids, tasks: tasks.content, rooms: current && !options.some((r) => r.id === current.id) ? [current, ...options] : options }
  }

  private findKidsGroup(groupId: number): Observable<KidsGroupInfo | undefined> {
    return this.service.getGroup(groupId).pipe(catchError((e: HttpErrorResponse) => (e.status === 404 ? of(undefined) : throwError(() => e))))
  }
}

function validAge(control: AbstractControl): ValidationErrors | null {
  const { minAge, maxAge } = control.value
  return minAge !== null && maxAge !== null && minAge > maxAge ? { age: true } : null
}
