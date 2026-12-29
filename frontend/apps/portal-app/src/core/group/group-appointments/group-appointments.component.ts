import { ChangeDetectionStrategy, Component, computed, inject, input, resource } from '@angular/core'
import { RouterLink } from '@angular/router'
import { MatButton } from '@angular/material/button'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { GroupAppointmentInfo, GroupAppointmentService } from '@open-event/portal'
import { LoadingBarComponent, toPromise } from '@open-event/shared'
import { GroupAppointmentCardComponent } from '../group-appointment-card/group-appointment-card.component'
import { GroupScope } from '../group-scope.util'

@Component({
  selector: 'portal-group-appointments',
  templateUrl: './group-appointments.component.html',
  imports: [RouterLink, MatButton, MatIcon, TranslatePipe, LoadingBarComponent, GroupAppointmentCardComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupAppointmentsComponent {
  private service = inject(GroupAppointmentService)

  readonly groupId = input.required<number>()
  readonly scope = input.required<GroupScope>()
  readonly canManage = input(false)
  readonly canCreate = input(false)
  readonly canMail = input(false)

  private appointmentResource = resource({
    params: this.groupId,
    loader: (p) => toPromise(this.service.getAppointments(p.params), p.abortSignal)
  })

  readonly loading = this.appointmentResource.isLoading
  readonly failed = computed(() => !!this.appointmentResource.error())
  readonly appointments = computed(() => (this.appointmentResource.hasValue() ? this.appointmentResource.value() : []))
  readonly waiting = computed(() => this.appointments().filter((a) => a.canAnswer && a.ownAnswer === 'OPEN').length)
  readonly visible = computed(() => this.canManage() || this.failed() || this.appointments().length > 0)

  reload() {
    this.appointmentResource.reload()
  }

  replace(appointment: GroupAppointmentInfo) {
    this.appointmentResource.update((list) => list?.map((a) => (a.id === appointment.id ? appointment : a)))
  }
}
