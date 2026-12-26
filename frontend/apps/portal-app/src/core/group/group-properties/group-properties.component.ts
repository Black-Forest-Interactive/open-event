import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { TranslatePipe } from '@ngx-translate/core'
import { GroupPropertyValue, isRating, toSteps } from '../group-property.util'

@Component({
  selector: 'portal-group-properties',
  templateUrl: './group-properties.component.html',
  imports: [TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupPropertiesComponent {
  values = input.required<GroupPropertyValue[]>()
  compact = input(false)

  readonly ratings = computed(() =>
    this.values()
      .filter((v) => isRating(v.property))
      .map((v) => ({ id: v.property.id, name: v.property.name, description: v.property.description, value: +v.value, steps: toSteps(v.property) }))
  )
}
