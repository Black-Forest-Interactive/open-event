import { DatePipe, NgTemplateOutlet } from '@angular/common'
import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { RouterLink } from '@angular/router'
import { TranslatePipe } from '@ngx-translate/core'
import { KidsGroupInfo, KidsStaffingInfo } from '@open-event/portal'
import { StaffingState, toStaffingRows } from '../kids-staffing.util'

const STYLES: Record<StaffingState, string> = {
  ok: 'bg-tertiary-container text-on-tertiary-container',
  low: 'bg-notice text-on-notice',
  none: 'bg-error-container text-on-error-container',
  neutral: 'bg-surface-container text-on-surface',
  canceled: 'bg-surface-container text-on-surface-variant'
}

@Component({
  selector: 'portal-kids-staffing',
  templateUrl: './kids-staffing.component.html',
  imports: [DatePipe, NgTemplateOutlet, RouterLink, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class KidsStaffingComponent {
  readonly groups = input.required<KidsGroupInfo[]>()
  readonly entries = input.required<KidsStaffingInfo[]>()

  readonly styles = STYLES
  readonly planned = computed(() => this.groups().filter((g) => this.entries().some((e) => e.groupId === g.groupId)))
  readonly rows = computed(() => toStaffingRows(this.entries(), this.planned()))
}
