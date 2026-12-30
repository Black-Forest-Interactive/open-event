import { ChangeDetectionStrategy, Component, computed, effect, inject, resource, signal } from '@angular/core'
import { DatePipe, DecimalPipe, Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { map } from 'rxjs'
import { Reference } from '@open-event/core'
import { GroupMailAttachment, GroupMailOption, GroupMailTarget, GroupService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { GroupScope } from '../group-scope.util'
import { checkMailFiles, MAIL_FILE_TYPES, MailFileError, MAX_MAIL_FILES, readAsBase64 } from './group-mail-file.util'
import { hasLink, toggleLink } from './group-mail-link.util'

const TARGET_ICONS: Record<GroupMailTarget, string> = { ALL: 'groups', LEADERS: 'shield_person', INVITED: 'event', ACCEPTED: 'check', OPEN: 'schedule' }

@Component({
  selector: 'portal-group-mail',
  templateUrl: './group-mail.component.html',
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule, RouterLink, MatButton, MatIconButton, MatFormFieldModule, MatIcon, MatInput, MatSlideToggle, TranslatePipe, LoadingBarComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupMailComponent {
  private service = inject(GroupService)
  private fb = inject(FormBuilder).nonNullable
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly scope: GroupScope = this.route.snapshot.data['scope'] ?? 'group'
  readonly icons = TARGET_ICONS
  readonly accept = MAIL_FILE_TYPES.map((t) => '.' + t).join(',')
  readonly maxFiles = MAX_MAIL_FILES
  readonly sending = signal(false)
  readonly files = signal<File[]>([])
  readonly fileError = signal<MailFileError | undefined>(undefined)
  private appointmentId = Number(this.route.snapshot.queryParamMap.get('appointment')) || undefined
  readonly target = signal<GroupMailTarget>(this.appointmentId ? 'INVITED' : 'ALL')

  readonly fg = this.fb.group({
    subject: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(200)]],
    message: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(5000)]],
    copy: true
  })

  readonly params = toSignal(this.route.paramMap.pipe(map((p) => ({ groupId: Number(p.get('id')) }))), { requireSync: true })
  private dataResource = resource({
    params: this.params,
    loader: (p) => this.load(p.params.groupId, p.abortSignal)
  })
  readonly data = computed(() => (this.dataResource.hasValue() ? this.dataResource.value() : undefined))
  readonly loading = this.dataResource.isLoading
  readonly selected = computed(() => this.data()?.options.find((o) => o.target === this.target() && o.amount > 0))

  constructor() {
    effect(() => {
      const title = this.appointmentId ? this.data()?.options.find((o) => o.appointmentId === this.appointmentId)?.title : undefined
      if (title && this.fg.controls.subject.pristine) this.fg.controls.subject.setValue(title)
    })
  }

  goBack() {
    this.location.back()
  }

  send() {
    const option = this.selected()
    if (this.sending() || !option) return
    if (this.fg.invalid) {
      this.fg.markAllAsTouched()
      return
    }
    this.sending.set(true)
    this.toAttachments()
      .then((attachments) => this.submit(option, attachments))
      .catch(() => this.fail())
  }

  addFiles(input: HTMLInputElement) {
    const files = [...this.files(), ...Array.from(input.files ?? [])]
    input.value = ''
    const error = checkMailFiles(files)
    this.fileError.set(error)
    if (!error) this.files.set(files)
  }

  hasLink(reference: Reference): boolean {
    return hasLink(this.fg.controls.message.value, reference)
  }

  toggleLink(reference: Reference) {
    const control = this.fg.controls.message
    control.setValue(toggleLink(control.value, reference))
    control.markAsDirty()
  }

  removeFile(file: File) {
    this.files.update((files) => files.filter((f) => f !== file))
    this.fileError.set(undefined)
  }

  private submit(option: GroupMailOption, attachments: GroupMailAttachment[]) {
    const { subject, message, copy } = this.fg.getRawValue()
    const { groupId } = this.params()
    const request = { target: option.target, appointmentId: option.appointmentId ?? null, subject: subject.trim(), message: message.trim(), copy, attachments }
    this.service.sendMail(groupId, request).subscribe({
      next: (result) => {
        this.toast.success(this.translate.instant(result.amount === 1 ? 'group.mail.sentOne' : 'group.mail.sent', { count: result.amount }))
        this.router.navigate(['/' + this.scope, 'details', groupId], { replaceUrl: true }).then()
      },
      error: () => this.fail()
    })
  }

  private fail() {
    this.sending.set(false)
    this.toast.error(this.translate.instant('group.mail.failed'))
  }

  private toAttachments(): Promise<GroupMailAttachment[]> {
    return Promise.all(this.files().map(async (file) => ({ name: file.name, data: await readAsBase64(file) })))
  }

  private async load(groupId: number, signal: AbortSignal) {
    const [info, options, references] = await Promise.all([
      toPromise(this.service.getGroup(groupId), signal),
      toPromise(this.service.getMailOptions(groupId, this.appointmentId), signal),
      toPromise(this.service.getReferences(groupId), signal).catch((): Reference[] => [])
    ])
    return { info, options, references }
  }
}
