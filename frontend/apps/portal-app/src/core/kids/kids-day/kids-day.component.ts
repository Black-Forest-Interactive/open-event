import { DatePipe } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal, output, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { GroupService, KidsDayInfo, KidsGroupInfo, KidsService, KidsServiceInfo } from '@open-event/portal'
import { ConfirmDialogComponent } from '@open-event/shared'
import { DateTime } from 'luxon'
import { Observable, switchMap } from 'rxjs'
import { GroupReferencesComponent } from '../../group/group-references/group-references.component'
import { toDaySource, toGroupSource } from '../../group/group-references/reference-source.util'
import { KidsAssignmentsComponent } from '../kids-assignments/kids-assignments.component'
import { KidsServiceFormComponent } from '../kids-service-form/kids-service-form.component'
import { countAssigned, createServiceForm, hasStarted, KidsServiceForm, toServiceRequest } from '../kids.util'

@Component({
  selector: 'portal-kids-day',
  templateUrl: './kids-day.component.html',
  imports: [
    DatePipe,
    ReactiveFormsModule,
    MatButton,
    MatIconButton,
    MatFormFieldModule,
    MatIcon,
    MatInput,
    TranslatePipe,
    GroupReferencesComponent,
    KidsServiceFormComponent,
    KidsAssignmentsComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsDayComponent {
  private service = inject(KidsService)
  private groupService = inject(GroupService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly group = input.required<KidsGroupInfo>()
  readonly day = input.required<KidsDayInfo>()
  readonly changed = output<KidsDayInfo>()
  readonly removed = output<KidsDayInfo>()

  private dayId = computed(() => this.day().id)
  private groupId = computed(() => this.group().groupId)
  readonly saving = signal(false)
  readonly editing = linkedSignal({ source: this.dayId, computation: () => false })
  readonly serviceForm = linkedSignal<number, { appointmentId?: number; form: KidsServiceForm } | undefined>({ source: this.dayId, computation: () => undefined })
  readonly daySource = computed(() => toDaySource(this.service, this.groupId(), this.dayId()))
  readonly groupSource = computed(() => toGroupSource(this.groupService, this.groupId()))
  readonly services = computed(() => {
    const now = DateTime.now()
    return this.day().services.map((data) => ({ data, active: data.status === 'ACTIVE', started: hasStarted(data, now), assigned: countAssigned(data.assignments) }))
  })
  readonly upcoming = computed(() => this.day().date >= DateTime.now().toISODate())

  readonly fg = inject(FormBuilder).nonNullable.group({
    theme: ['', Validators.maxLength(255)],
    program: ['', Validators.maxLength(255)],
    note: ['', Validators.maxLength(2000)]
  })

  refresh() {
    this.service.getDay(this.groupId(), this.dayId()).subscribe({
      next: (day) => this.changed.emit(day),
      error: () => this.fail()
    })
  }

  edit() {
    const { theme, program, note } = this.day()
    this.fg.reset({ theme, program, note })
    this.editing.set(true)
  }

  save() {
    if (this.fg.invalid) return
    const { theme, program, note } = this.fg.getRawValue()
    this.run(this.service.updateDay(this.groupId(), this.dayId(), { theme: theme.trim(), program: program.trim(), note: note.trim() }), 'kids.message.saved')
  }

  setCanceled(canceled: boolean) {
    const action = this.service.setCanceled(this.groupId(), this.dayId(), canceled)
    if (canceled) this.confirm('cancelDay', () => this.run(action, 'kids.message.dayCanceled'))
    else this.run(action, 'kids.message.saved')
  }

  removeDay() {
    const day = this.day()
    this.confirm('deleteDay', () => {
      this.saving.set(true)
      this.service.deleteDay(this.groupId(), day.id).subscribe({
        next: () => {
          this.saving.set(false)
          this.toast.success(this.translate.instant('kids.message.dayDeleted'))
          this.removed.emit(day)
        },
        error: () => this.fail()
      })
    })
  }

  openService(service?: KidsServiceInfo) {
    this.serviceForm.set({ appointmentId: service?.appointmentId, form: createServiceForm(service && toServiceRequest(service)) })
  }

  saveService() {
    const value = this.serviceForm()
    if (!value || value.form.invalid) return
    const request = value.form.getRawValue()
    const save$ = value.appointmentId ? this.service.updateService(this.groupId(), this.dayId(), value.appointmentId, request) : this.service.addService(this.groupId(), this.dayId(), request)
    this.run(this.reloadAfter(save$), 'kids.message.saved')
  }

  cancelService(service: KidsServiceInfo) {
    this.confirm('cancelService', () => this.run(this.reloadAfter(this.service.cancelService(this.groupId(), this.dayId(), service.appointmentId)), 'kids.message.serviceCanceled'))
  }

  setChildren(service: KidsServiceInfo, field: HTMLInputElement) {
    const children = field.value === '' ? null : Number(field.value)
    if (children === service.children) return
    if (!field.validity.valid) {
      field.value = `${service.children ?? ''}`
      this.toast.error(this.translate.instant('kids.message.childrenInvalid'))
      return
    }
    this.run(this.reloadAfter(this.service.setChildren(this.groupId(), this.dayId(), service.appointmentId, children)), 'kids.message.childrenSaved')
  }

  private reloadAfter(action: Observable<unknown>): Observable<KidsDayInfo> {
    const [groupId, dayId] = [this.groupId(), this.dayId()]
    return action.pipe(switchMap(() => this.service.getDay(groupId, dayId)))
  }

  private confirm(key: string, action: () => void) {
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: `kids.dialog.${key}.title`, text: `kids.dialog.${key}.question` } })
      .afterClosed()
      .subscribe((result) => {
        if (result) action()
      })
  }

  private run(action: Observable<KidsDayInfo>, message: string) {
    if (this.saving()) return
    this.saving.set(true)
    action.subscribe({
      next: (day) => {
        this.saving.set(false)
        this.editing.set(false)
        this.serviceForm.set(undefined)
        this.toast.success(this.translate.instant(message))
        this.changed.emit(day)
      },
      error: () => this.fail()
    })
  }

  private fail() {
    this.saving.set(false)
    this.toast.error(this.translate.instant('action.error'))
  }
}
