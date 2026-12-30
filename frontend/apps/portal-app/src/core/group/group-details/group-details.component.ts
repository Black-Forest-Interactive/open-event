import { ChangeDetectionStrategy, Component, computed, inject, resource, signal, viewChild } from '@angular/core'
import { Clipboard } from '@angular/cdk/clipboard'
import { DatePipe, Location } from '@angular/common'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute, RouterLink } from '@angular/router'
import { MatButton, MatIconButton } from '@angular/material/button'
import { MatDialog } from '@angular/material/dialog'
import { MatIcon } from '@angular/material/icon'
import { MatTooltip } from '@angular/material/tooltip'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { map, Observable } from 'rxjs'
import { GroupMemberInfo, GroupService } from '@open-event/portal'
import { ConfirmDialogComponent, LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe, AreaMapComponent, AvatarComponent, EventDateTileComponent } from '@open-event/ui'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'
import { GroupAnnouncementsComponent } from '../group-announcements/group-announcements.component'
import { GroupAppointmentsComponent } from '../group-appointments/group-appointments.component'
import { GroupChannelsComponent } from '../group-channels/group-channels.component'
import { GroupEventsComponent } from '../group-events/group-events.component'
import { GroupInvitationComponent } from '../group-invitation/group-invitation.component'
import { GroupMeetingPlacesComponent } from '../group-meeting-places/group-meeting-places.component'
import { GroupJoinComponent } from '../group-join/group-join.component'
import { GroupReferencesComponent } from '../group-references/group-references.component'
import { GroupTasksComponent } from '../group-tasks/group-tasks.component'
import { toGroupSource } from '../group-references/reference-source.util'
import { GroupPropertiesComponent } from '../group-properties/group-properties.component'
import { isRating, toLabels } from '../group-property.util'
import { getGroupScope, GroupScope } from '../group-scope.util'

@Component({
  selector: 'portal-group-details',
  templateUrl: './group-details.component.html',
  imports: [
    DatePipe,
    RouterLink,
    MatButton,
    MatIconButton,
    MatIcon,
    MatTooltip,
    TranslatePipe,
    LoadingBarComponent,
    AccountDisplayNamePipe,
    AvatarComponent,
    EventDateTileComponent,
    GroupAnnouncementsComponent,
    GroupAppointmentsComponent,
    GroupChannelsComponent,
    GroupEventsComponent,
    GroupInvitationComponent,
    GroupJoinComponent,
    GroupTasksComponent,
    GroupReferencesComponent,
    GroupMeetingPlacesComponent,
    AreaMapComponent,
    GroupPropertiesComponent
  ],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupDetailsComponent {
  private service = inject(GroupService)
  private route = inject(ActivatedRoute)
  private location = inject(Location)
  private clipboard = inject(Clipboard)
  private dialog = inject(MatDialog)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  private dashboardService = inject(DashboardService)

  readonly showTasks = computed(() => this.info()?.group.type === 'TEAM' && this.canManageMembers())
  readonly showKidsPlan = computed(() => this.kids() && this.dashboardService.isModuleActive('worship') && (this.active() || this.canManageMembers()))
  readonly eventsActive = computed(() => this.dashboardService.isModuleActive('event'))
  readonly processing = signal(false)
  private appointments = viewChild(GroupAppointmentsComponent)

  private groupId = toSignal(this.route.paramMap.pipe(map((p) => Number(p.get('id')) || undefined)))
  private infoResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getGroup(p.params), p.abortSignal)
  })

  readonly info = computed(() => (this.infoResource.hasValue() ? this.infoResource.value() : undefined))
  readonly scope = computed<GroupScope>(() => {
    const type = this.info()?.group.type
    return type ? getGroupScope(type) : (this.route.snapshot.data['scope'] ?? 'group')
  })
  readonly home = computed(() => this.scope() === 'group')
  readonly kids = computed(() => this.info()?.group.type === 'KIDS')
  readonly referenceSource = computed(() => {
    const id = this.groupId()
    return id ? toGroupSource(this.service, id) : undefined
  })
  readonly icon = computed(() => (this.home() ? 'diversity_3' : this.kids() ? 'child_care' : 'groups'))
  readonly reloading = this.infoResource.isLoading
  readonly active = computed(() => this.info()?.membership?.status === 'ACTIVE')
  readonly canEdit = computed(() => this.info()?.canEdit ?? false)
  readonly canManageMembers = computed(() => this.info()?.canManageMembers ?? false)
  readonly showJoin = computed(() => !this.active() && this.info()?.group.status === 'ACTIVE')
  readonly canLeave = computed(() => this.info()?.canLeave ?? false)
  readonly areas = computed(() => {
    const area = this.info()?.area
    return area ? [area] : []
  })
  readonly properties = computed(() => this.info()?.properties ?? [])
  readonly hasRatings = computed(() => this.properties().some((p) => isRating(p.property)))
  readonly labels = computed(() => [...(this.info()?.audiences ?? []).map((a) => a.name), ...(this.info()?.categories ?? []).map((c) => c.name), ...toLabels(this.properties())])

  private memberResource = resource({
    params: () => (this.active() || this.canManageMembers() ? this.groupId() : undefined),
    loader: (p) => toPromise(this.service.getMembers(p.params), p.abortSignal)
  })
  private allMembers = computed(() => (this.memberResource.hasValue() ? this.memberResource.value() : []))
  readonly members = computed(() => this.allMembers().filter((m) => m.status === 'ACTIVE'))
  readonly leaders = computed(() =>
    (this.info()?.leaders ?? []).map((account) => {
      const member = this.members().find((m) => m.account.id === account.id)
      return { account, email: member?.account.email ?? '', details: (member?.responsibilities ?? []).map((r) => r.name).join(', ') }
    })
  )
  readonly requests = computed(() => this.allMembers().filter((m) => m.status === 'REQUESTED'))

  goBack() {
    this.location.back()
  }

  share() {
    const copied = this.clipboard.copy(window.location.href)
    this.translate.get(copied ? 'event.message.linkCopied' : 'action.error').subscribe((msg) => (copied ? this.toast.success(msg) : this.toast.error(msg)))
  }

  reload() {
    this.infoResource.reload()
    this.memberResource.reload()
    this.appointments()?.reload()
  }

  confirm(member: GroupMemberInfo) {
    this.run((id) => this.service.confirmMember(id, member.id), 'group.message.confirmed')
  }

  reject(member: GroupMemberInfo) {
    this.run((id) => this.service.rejectMember(id, member.id), 'group.message.rejected')
  }

  leave() {
    this.dialog
      .open(ConfirmDialogComponent, { width: '400px', data: { title: `${this.scope()}.dialog.leave.title`, text: `${this.scope()}.dialog.leave.question` } })
      .afterClosed()
      .subscribe((result) => {
        if (result) this.run((id) => this.service.leave(id), `${this.scope()}.message.left`)
      })
  }

  private run(action: (id: number) => Observable<unknown>, messageKey: string) {
    const id = this.groupId()
    if (!id || this.processing()) return
    this.processing.set(true)
    action(id).subscribe({
      next: () => {
        this.processing.set(false)
        this.translate.get(messageKey).subscribe((msg) => this.toast.success(msg))
        this.reload()
      },
      error: () => {
        this.processing.set(false)
        this.translate.get('action.error').subscribe((msg) => this.toast.error(msg))
        this.reload()
      }
    })
  }
}
