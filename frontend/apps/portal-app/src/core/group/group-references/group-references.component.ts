import { ChangeDetectionStrategy, Component, computed, inject, input, output, resource, signal } from '@angular/core'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { MatAutocompleteModule } from '@angular/material/autocomplete'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatTooltip } from '@angular/material/tooltip'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { Reference, ReferenceChangeRequest } from '@open-event/core'
import { ConfirmDialogComponent, toPromise } from '@open-event/shared'
import { move, ReferenceSection, toSections } from './reference-section.util'
import { ReferenceSource } from './reference-source.util'

@Component({
  selector: 'portal-group-references',
  templateUrl: './group-references.component.html',
  imports: [ReactiveFormsModule, MatAutocompleteModule, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatTooltip, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupReferencesComponent {
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  source = input.required<ReferenceSource>()
  heading = input('group.reference.title')
  canChange = input(false)
  hideEmpty = input(false)
  changed = output<void>()

  readonly fg = inject(FormBuilder).nonNullable.group({
    title: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)]],
    url: ['', [Validators.required, Validators.pattern(/^\s*https:\/\/[^\s/]+\S*\s*$/), Validators.maxLength(2000)]],
    section: ['', [Validators.maxLength(255)]],
    description: ['', [Validators.maxLength(255)]]
  })
  readonly editing = signal(false)
  readonly sorting = signal(false)
  readonly saving = signal(false)
  private selectedId = signal<number | undefined>(undefined)

  private referenceResource = resource({
    params: this.source,
    loader: (p) => toPromise(p.params.load(), p.abortSignal)
  })

  readonly references = computed(() => (this.referenceResource.hasValue() ? this.referenceResource.value() : []))
  readonly sections = computed(() => toSections(this.references()))
  readonly sectionNames = computed(() => this.sections().flatMap((s) => s.name || []))
  readonly loading = this.referenceResource.isLoading
  readonly error = this.referenceResource.error

  create() {
    this.fg.reset()
    this.selectedId.set(undefined)
    this.editing.set(true)
  }

  edit(reference: Reference) {
    this.fg.reset({ title: reference.title, url: reference.url, section: reference.section, description: reference.description })
    this.selectedId.set(reference.id)
    this.editing.set(true)
  }

  close() {
    this.editing.set(false)
  }

  moveSection(index: number, offset: number) {
    this.sort(move(this.sections(), index, offset))
  }

  moveReference(section: ReferenceSection, index: number, offset: number) {
    this.sort(this.sections().map((s) => (s === section ? { ...s, references: move(s.references, index, offset) } : s)))
  }

  save() {
    if (this.saving()) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    const value = this.fg.getRawValue()
    const request = new ReferenceChangeRequest(value.title.trim(), value.url.trim(), value.section.trim(), value.description.trim())
    const id = this.selectedId()
    this.saving.set(true)
    const saved$ = id ? this.source().update(id, request) : this.source().add(request)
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
        this.source()
          .remove(reference.id)
          .subscribe({
            next: () => this.finish('group.message.referenceRemoved'),
            error: () => this.handleError()
          })
      })
  }

  isPublished(reference: Reference & { published?: boolean }): boolean {
    return reference.published ?? false
  }

  togglePublished(reference: Reference) {
    const published = !this.isPublished(reference)
    const request = this.source().publish?.(reference.id, published)
    if (!request || this.saving()) return
    this.saving.set(true)
    request.subscribe({
      next: () => this.finish(published ? 'group.message.referencePublished' : 'group.message.referenceHidden'),
      error: () => this.handleError()
    })
  }

  private sort(sections: ReferenceSection[]) {
    if (this.saving()) return
    this.saving.set(true)
    const ids = sections.flatMap((s) => s.references.map((r) => r.id))
    this.source()
      .sort(ids)
      .subscribe({
        next: (references) => {
          this.saving.set(false)
          this.referenceResource.set(references)
        },
        error: () => {
          this.handleError()
          this.referenceResource.reload()
        }
      })
  }

  private finish(messageKey: string) {
    this.saving.set(false)
    this.close()
    this.translate.get(messageKey).subscribe((msg) => this.toast.success(msg))
    this.referenceResource.reload()
    this.changed.emit()
  }

  private handleError() {
    this.saving.set(false)
    this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
  }
}
