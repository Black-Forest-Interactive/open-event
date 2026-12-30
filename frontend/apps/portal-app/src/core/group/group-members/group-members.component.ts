import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, resource, signal } from '@angular/core'
import { DatePipe, Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatError, MatFormField, MatLabel } from '@angular/material/form-field'
import { MatIcon } from '@angular/material/icon'
import { MatInput } from '@angular/material/input'
import { MatSlideToggle } from '@angular/material/slide-toggle'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { map, Observable } from 'rxjs'
import { MEMBER_ROLES, MemberRole, MemberSharingRequest } from '@open-event/core'
import { GroupMemberInfo, GroupService, ResponsibilityService } from '@open-event/portal'
import { ConfirmDialogComponent, LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, AvatarComponent, BoardSearchComponent } from '@open-event/ui'
import { GroupChannelsComponent } from '../group-channels/group-channels.component'
import { getGroupScope, GroupScope } from '../group-scope.util'

const MAX_OPTIONS = 200
const EMAIL_PATTERN = /^\s*[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\s*$/

@Component({
  selector: 'portal-group-members',
  templateUrl: './group-members.component.html',
  imports: [
    DatePipe,
    RouterLink,
    MatButton,
    MatIconButton,
    MatIcon,
    MatFormField,
    MatLabel,
    MatError,
    MatInput,
    ReactiveFormsModule,
    MatSlideToggle,
    TranslatePipe,
    LoadingBarComponent,
    AccountDisplayNamePipe,
    AvatarComponent,
    BoardSearchComponent,
    GroupChannelsComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupMembersComponent {
  private service = inject(GroupService)
  private responsibilityService = inject(ResponsibilityService)
  private route = inject(ActivatedRoute)
  private dialog = inject(MatDialog)
  private location = inject(Location)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly roles = MEMBER_ROLES
  readonly query = signal('')
  readonly editId = signal<number | undefined>(undefined)
  readonly saving = signal(false)
  readonly adding = signal(false)
  readonly form = inject(FormBuilder).nonNullable.group({
    firstName: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.pattern(EMAIL_PATTERN), Validators.maxLength(255)]]
  })

  private groupId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')) || undefined)))
  private infoResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getGroup(p.params), p.abortSignal)
  })
  private memberResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getMembers(p.params), p.abortSignal)
  })

  readonly info = computed(() => (this.infoResource.hasValue() ? this.infoResource.value() : undefined))
  readonly active = computed(() => this.info()?.membership?.status === 'ACTIVE')
  readonly scope = computed<GroupScope>(() => {
    const type = this.info()?.group.type
    return type ? getGroupScope(type) : (this.route.snapshot.data['scope'] ?? 'group')
  })
  readonly reloading = computed(() => this.infoResource.isLoading() || this.memberResource.isLoading())
  readonly loaded = computed(() => this.memberResource.hasValue())
  readonly members = computed(() => (this.memberResource.hasValue() ? this.memberResource.value() : []).filter((m) => m.status === 'ACTIVE'))
  readonly assignedIds = computed(
    () =>
      this.members()
        .find((m) => m.id === this.editId())
        ?.responsibilities.map((r) => r.id) ?? []
  )
  private responsibilityResource = resource({
    params: () => this.members().some((m) => m.canChangeResponsibilities) || undefined,
    loader: (p) => toPromise(this.responsibilityService.getResponsibilities(0, MAX_OPTIONS), p.abortSignal)
  })
  readonly responsibilities = computed(() => (this.responsibilityResource.hasValue() ? this.responsibilityResource.value().content : []))
  readonly filteredMembers = computed(() => {
    const query = this.query().trim().toLowerCase()
    return this.members().filter((m) => `${m.account.firstName} ${m.account.lastName} ${m.account.name}`.toLowerCase().includes(query))
  })
  readonly sharePhone = linkedSignal(() => this.info()?.membership?.sharePhone ?? false)
  readonly shareEmail = linkedSignal(() => this.info()?.membership?.shareEmail ?? false)
  readonly shareBirthday = linkedSignal(() => this.info()?.membership?.shareBirthday ?? false)

  goBack() {
    this.location.back()
  }

  toggleEdit(member: GroupMemberInfo) {
    this.editId.update((id) => (id === member.id ? undefined : member.id))
  }

  setRole(member: GroupMemberInfo, role: MemberRole) {
    if (member.role === role) return
    if (member.id !== this.info()?.membership?.id) {
      this.change((id) => this.service.setMemberRole(id, member.id, role), 'group.message.roleSaved')
      return
    }
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'group.dialog.ownRole.title', text: 'group.dialog.ownRole.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (result) this.change((id) => this.service.setMemberRole(id, member.id, role), 'group.message.roleSaved')
      })
  }

  toggleResponsibility(member: GroupMemberInfo, responsibilityId: number) {
    const assigned = this.assignedIds()
    const ids = assigned.includes(responsibilityId) ? assigned.filter((v) => v !== responsibilityId) : [...assigned, responsibilityId]
    this.change((id) => this.service.setMemberResponsibilities(id, member.id, ids), 'group.message.responsibilitiesSaved')
  }

  addMember() {
    const id = this.groupId()
    if (!id || this.saving()) return
    if (this.form.invalid) {
      this.form.markAllAsTouched()
      return
    }
    this.saving.set(true)
    this.service.addMember(id, this.form.getRawValue()).subscribe({
      next: () => {
        this.form.reset()
        this.adding.set(false)
        this.finish('group.message.memberAdded', true)
      },
      error: () => this.finish('group.message.memberAddFailed', false)
    })
  }

  removeMember(member: GroupMemberInfo) {
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: 'group.dialog.removeMember.title', text: 'group.dialog.removeMember.question' } })
      .afterClosed()
      .subscribe((result) => {
        if (result) this.change((id) => this.service.removeMember(id, member.id), 'group.message.memberRemoved')
      })
  }

  private change(action: (id: number) => Observable<unknown>, messageKey: string) {
    const id = this.groupId()
    if (!id || this.saving()) return
    this.saving.set(true)
    action(id).subscribe({
      next: () => this.finish(messageKey, true),
      error: () => this.finish('action.error', false)
    })
  }

  private finish(messageKey: string, success: boolean) {
    this.saving.set(false)
    this.translate.get(messageKey).subscribe((msg) => (success ? this.toast.success(msg) : this.toast.error(msg)))
    this.infoResource.reload()
    this.memberResource.reload()
  }

  updateSharing(sharePhone: boolean, shareEmail: boolean, shareBirthday: boolean) {
    const id = this.groupId()
    if (!id) return
    const previous = { sharePhone: this.sharePhone(), shareEmail: this.shareEmail(), shareBirthday: this.shareBirthday() }
    this.sharePhone.set(sharePhone)
    this.shareEmail.set(shareEmail)
    this.shareBirthday.set(shareBirthday)
    this.saving.set(true)
    this.service.updateSharing(id, new MemberSharingRequest(sharePhone, shareEmail, shareBirthday)).subscribe({
      next: () => {
        this.saving.set(false)
        this.translate.get('group.message.sharingSaved').subscribe((msg) => this.toast.success(msg))
      },
      error: () => {
        this.saving.set(false)
        this.sharePhone.set(previous.sharePhone)
        this.shareEmail.set(previous.shareEmail)
        this.shareBirthday.set(previous.shareBirthday)
        this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
      }
    })
  }
}
