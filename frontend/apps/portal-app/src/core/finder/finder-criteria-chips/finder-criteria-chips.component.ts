import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core'
import { MatIcon } from '@angular/material/icon'
import { TranslatePipe } from '@ngx-translate/core'
import { EventSearchRequest } from '@open-event/core'
import { getCategoryStyle } from '@open-event/ui'

interface CriteriaChip {
  key: string
  label: string
  color: string
  tint: string
  out: boolean
}

const AUDIENCE_STYLE = { color: 'var(--mat-sys-on-surface-variant)', tint: 'var(--mat-sys-surface-container)' }

@Component({
  selector: 'portal-finder-criteria-chips',
  templateUrl: './finder-criteria-chips.component.html',
  styleUrl: './finder-criteria-chips.component.scss',
  imports: [MatIcon, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class FinderCriteriaChipsComponent {
  request = input.required<EventSearchRequest>()
  showAvailable = input(false)

  readonly chips = computed<CriteriaChip[]>(() => {
    const r = this.request()
    const category = (name: string, out: boolean) => {
      const { color, tint } = getCategoryStyle(name)
      return { key: 'c' + name, label: name, color, tint, out }
    }
    const audience = (name: string, out: boolean) => ({ key: 'a' + name, label: name, ...AUDIENCE_STYLE, out })
    return [
      ...(r.categories ?? []).map((c) => category(c, false)),
      ...(r.excludedCategories ?? []).map((c) => category(c, true)),
      ...(r.audiences ?? []).map((a) => audience(a, false)),
      ...(r.excludedAudiences ?? []).map((a) => audience(a, true))
    ]
  })
}
