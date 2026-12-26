import { ChangeDetectionStrategy, Component, computed, inject, input, resource, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Reference, ReferenceChangeRequest } from '@open-event/core'
import { GroupService } from '@open-event/portal'
import { ConfirmDialogComponent, toPromise } from '@open-event/shared'

@Component({
  selector: 'portal-group-references',
  templateUrl: './group-references.component.html',
  imports: [ReactiveFormsModule, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupReferencesComponent {
  private service = inject(GroupService)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  groupId = input.required<number>()
  canChange = input(false)

  readonly fg = inject(FormBuilder).nonNullable.group({
    title: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    url: ['', [Validators.required, Validators.pattern(/^\s*https:\/\/[^\s/]+\S*\s*$/), Validators.maxLength(2000)]]
  })
  readonly editing = signal(false)
  readonly saving = signal(false)
  private selectedId = signal<number | undefined>(undefined)

  private referenceResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getReferences(p.params), p.abortSignal)
  })

  readonly references = computed(() => (this.referenceResource.hasValue() ? this.referenceResource.value() : []))
  readonly loading = this.referenceResource.isLoading
  readonly error = this.referenceResource.error

  create() {
    this.fg.reset()
    this.selectedId.set(undefined)
    this.editing.set(true)
  }

  edit(reference: Reference) {
    this.fg.reset({ title: reference.title, url: reference.url })
    this.selectedId.set(reference.id)
    this.editing.set(true)
  }

  close() {
    this.editing.set(false)
  }

  save() {
    if (this.saving()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const value = this.fg.getRawValue()
    const request = new ReferenceChangeRequest(value.title.trim(), value.url.trim())
    const id = this.selectedId()
    this.saving.set(true)
    const saved$ = id ? this.service.updateReference(this.groupId(), id, request) : this.service.addReference(this.groupId(), request)
    saved$.subscribe({
      next: () => this.finish('group.message.referenceSaved'),
      error: () => this.handleError()
    })
  }

  remove(reference: Reference) {
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'group.dialog.reference.title', text: 'group.dialog.reference.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return
        this.saving.set(true)
        this.service.removeReference(this.groupId(), reference.id).subscribe({
          next: () => this.finish('group.message.referenceRemoved'),
          error: () => this.handleError()
        })
      })
  }

  private finish(messageKey: string) {
    this.saving.set(false)
    this.close()
    this.translate.get(messageKey).subscribe((msg) => this.toast.success(msg))
    this.referenceResource.reload()
  }

  private handleError() {
    this.saving.set(false)
    this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
  }
}
