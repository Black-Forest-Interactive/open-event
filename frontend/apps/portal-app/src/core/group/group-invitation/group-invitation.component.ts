import { ChangeDetectionStrategy, Component, computed, inject, input, resource, signal } from '@angular/core'
import { Clipboard } from '@angular/cdk/clipboard'
import { HttpErrorResponse } from '@angular/common/http'
import { DatePipe, Location } from '@angular/common'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe, TranslateService } from '@ngx-translate/core'
import { HotToastService } from '@ngxpert/hot-toast'
import { catchError, map, Observable, of, throwError } from 'rxjs'
import { GroupInvitationLink, GroupService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'

@Component({
  selector: 'portal-group-invitation',
  templateUrl: './group-invitation.component.html',
  imports: [DatePipe, MatButton, MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupInvitationComponent {
  private service = inject(GroupService)
  private location = inject(Location)
  private clipboard = inject(Clipboard)
  private toast = inject(HotToastService)
  private translate = inject(TranslateService)

  readonly groupId = input.required<number>()

  private invitationResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.load(p.params), p.abortSignal)
  })

  readonly processing = signal(false)
  readonly failed = computed(() => !!this.invitationResource.error())
  readonly loading = this.invitationResource.isLoading
  readonly invitation = computed(() => (this.invitationResource.hasValue() ? this.invitationResource.value() : null))
  readonly url = computed(() => {
    const invitation = this.invitation()
    return invitation ? window.location.origin + this.location.prepareExternalUrl(`/team/invitation/${invitation.token}`) : ''
  })

  create() {
    this.run(this.service.createInvitation(this.groupId()), 'team.invitation.created')
  }

  revoke() {
    this.run(this.service.revokeInvitation(this.groupId()).pipe(map(() => null)), 'team.invitation.revoked')
  }

  copy() {
    const copied = this.clipboard.copy(this.url())
    this.show(copied, copied ? 'team.invitation.copied' : 'action.error')
  }

  private load(groupId: number): Observable<GroupInvitationLink | null> {
    return this.service.getInvitation(groupId).pipe(catchError((error) => (error instanceof HttpErrorResponse && error.status === 404 ? of(null) : throwError(() => error))))
  }

  private run(action: Observable<GroupInvitationLink | null>, message: string) {
    if (this.processing()) return
    this.processing.set(true)
    action.subscribe({
      next: (result) => {
        this.processing.set(false)
        this.invitationResource.set(result)
        this.show(true, message)
      },
      error: () => {
        this.processing.set(false)
        this.show(false, 'action.error')
        this.invitationResource.reload()
      }
    })
  }

  private show(success: boolean, key: string) {
    const text = this.translate.instant(key)
    if (success) this.toast.success(text)
    else this.toast.error(text)
  }
}
