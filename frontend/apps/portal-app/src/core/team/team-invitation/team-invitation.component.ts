import { ChangeDetectionStrategy, Component, computed, inject, resource, signal } from '@angular/core'
import { DatePipe } from '@angular/common'
import { HttpErrorResponse } from '@angular/common/http'
import { toSignal } from '@angular/core/rxjs-interop'
import { ActivatedRoute, Router, RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { catchError, map, of, throwError } from 'rxjs'
import { GroupInvitationInfo, GroupService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { AccountDisplayNamePipe } from '@open-event/ui'
import { DashboardService } from '../../../shared/dashboard/dashboard.service'
import { getGroupScope } from '../../group/group-scope.util'

@Component({
  selector: 'portal-team-invitation',
  templateUrl: './team-invitation.component.html',
  imports: [DatePipe, RouterLink, MatButton, MatIcon, TranslatePipe, LoadingBarComponent, AccountDisplayNamePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class TeamInvitationComponent {
  private service = inject(GroupService)
  private dashboardService = inject(DashboardService)
  private router = inject(Router)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  private token = toSignal(inject(ActivatedRoute).paramMap.pipe(map((p) => p.get('token') ?? undefined)))
  private infoResource = resource({
    params: this.token,
    loader: (p) =>
      toPromise(this.service.findInvitation(p.params).pipe(catchError((error) => (error instanceof HttpErrorResponse && error.status === 404 ? of(null) : throwError(() => error)))), p.abortSignal)
  })

  readonly processing = signal(false)
  readonly loading = this.infoResource.isLoading
  readonly failed = computed(() => !!this.infoResource.error())
  readonly info = computed(() => (this.infoResource.hasValue() ? this.infoResource.value() : null))
  readonly icon = computed(() => {
    const type = this.info()?.type
    return type === 'HOME' ? 'diversity_3' : type === 'KIDS' ? 'child_care' : 'groups'
  })
  readonly link = computed(() => {
    const info = this.info()
    return info ? getLink(info) : '/team'
  })

  accept(info: GroupInvitationInfo) {
    const token = this.token()
    if (!token || this.processing()) return
    this.processing.set(true)
    this.service.acceptInvitation(token).subscribe({
      next: () => {
        this.toast.success(this.translate.instant('team.invitation.joined', { name: info.title }))
        this.dashboardService.reloadMenu()
        this.router.navigate([getLink(info)], { replaceUrl: true }).then()
      },
      error: () => {
        this.processing.set(false)
        this.toast.error(this.translate.instant('action.error'))
        this.reload()
      }
    })
  }

  reload() {
    this.infoResource.reload()
  }
}

function getLink(info: GroupInvitationInfo): string {
  return `/${getGroupScope(info.type)}/details/${info.groupId}`
}
