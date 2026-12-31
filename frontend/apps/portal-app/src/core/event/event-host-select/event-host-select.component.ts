import { ChangeDetectionStrategy, Component, computed, inject, input, output, resource } from '@angular/core'
import { MatFormFieldModule } from '@angular/material/form-field'
import { MatSelectModule } from '@angular/material/select'
import { TranslatePipe } from '@ngx-translate/core'
import { GroupService } from '@open-event/portal'
import { toPromise } from '@open-event/shared'

@Component({
  selector: 'portal-event-host-select',
  templateUrl: './event-host-select.component.html',
  imports: [MatFormFieldModule, MatSelectModule, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class EventHostSelectComponent {
  private service = inject(GroupService)

  value = input<number | null>(null)
  disabled = input(false)
  valueChange = output<number | null>()

  private optionResource = resource({ loader: (p) => toPromise(this.service.getEventHostOptions(), p.abortSignal) })
  readonly options = computed(() => (this.optionResource.hasValue() ? (this.optionResource.value() ?? []) : []))
}
