import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { DatePipe } from '@angular/common'
import { RouterLink } from '@angular/router'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { Property } from '@open-event/core'
import { GroupSearchEntry } from '@open-event/portal'
import { AccountDisplayNamePipe, AvatarComponent } from '@open-event/ui'
import { GroupPropertiesComponent } from '../group-properties/group-properties.component'
import { GroupPropertyValue, toLabels } from '../group-property.util'

@Component({
  selector: 'portal-group-card',
  templateUrl: './group-card.component.html',
  imports: [DatePipe, RouterLink, MatIcon, TranslatePipe, AccountDisplayNamePipe, AvatarComponent, GroupPropertiesComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupCardComponent {
  data = input.required<GroupSearchEntry>()
  properties = input.required<Property[]>()

  readonly schedules = computed(() => this.data().schedules)
  readonly first = computed(() => this.schedules().at(0))
  readonly values = computed<GroupPropertyValue[]>(() =>
    this.data().properties.flatMap((p) => {
      const property = this.properties().find((x) => x.id === p.id)
      return property ? [{ property, value: p.value }] : []
    })
  )
  readonly labels = computed(() => [...this.data().audiences, ...toLabels(this.values())])
}
