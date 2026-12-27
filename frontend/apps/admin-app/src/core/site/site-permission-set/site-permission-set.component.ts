import { ChangeDetectionStrategy, Component, inject, input, OnInit, output, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton } from '@angular/material/button'
import { MatCheckbox } from '@angular/material/checkbox'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { SiteService } from '@open-event/admin'
import { PermissionSet, PermissionSetChangeRequest } from '@open-event/core'
import { getErrorKey } from '../site-error'
import { SitePermissionAssignmentComponent } from '../site-permission-assignment/site-permission-assignment.component'

@Component({
  selector: 'admin-site-permission-set',
  templateUrl: './site-permission-set.component.html',
  imports: [ReactiveFormsModule, MatButton, MatCheckbox, MatFormFieldModule, MatIcon, MatInput, TranslatePipe, SitePermissionAssignmentComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class SitePermissionSetComponent implements OnInit {
  private service = inject(SiteService)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)
  private fb = inject(FormBuilder).nonNullable

  readonly siteId = input.required<number>()
  readonly permissionSet = input<PermissionSet>()
  readonly roles = input.required<string[]>()

  readonly saved = output<PermissionSet>()
  readonly deleted = output<PermissionSet>()
  readonly closed = output<void>()

  readonly fg = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    description: ['']
  })
  readonly selectedRoles = signal<string[]>([])
  readonly confirming = signal(false)
  readonly processing = signal(false)

  ngOnInit() {
    const permissionSet = this.permissionSet()
    if (!permissionSet) return
    this.fg.reset({ name: permissionSet.name, description: permissionSet.description })
    this.selectedRoles.set(permissionSet.roles)
  }

  toggleRole(role: string, checked: boolean) {
    this.selectedRoles.update((roles) => (checked ? [...roles, role] : roles.filter((r) => r !== role)))
  }

  save() {
    if (this.processing()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const value = this.fg.getRawValue()
    const request = new PermissionSetChangeRequest(value.name.trim(), value.description.trim(), this.selectedRoles())
    const id = this.permissionSet()?.id
    this.processing.set(true)
    const saved$ = id ? this.service.updatePermissionSet(this.siteId(), id, request) : this.service.createPermissionSet(this.siteId(), request)
    saved$.subscribe({
      next: (result) => {
        this.finish('site.permission.message.saved')
        this.saved.emit(result)
      },
      error: (error) => this.fail(getErrorKey(error, 'site.permission.message.saveFailed'))
    })
  }

  delete(permissionSet: PermissionSet) {
    if (this.processing()) return
    this.processing.set(true)
    this.service.deletePermissionSet(this.siteId(), permissionSet.id).subscribe({
      next: () => {
        this.finish('site.permission.message.deleted')
        this.deleted.emit(permissionSet)
      },
      error: (error) => this.fail(getErrorKey(error, 'site.permission.message.deleteFailed'))
    })
  }

  private finish(key: string) {
    this.processing.set(false)
    this.toast.success(this.translate.instant(key))
  }

  private fail(key: string) {
    this.processing.set(false)
    this.toast.error(this.translate.instant(key))
  }
}
