import { ChangeDetectionStrategy, Component, computed, inject, output, resource, signal } from '@angular/core'
import { takeUntilDestroyed } from '@angular/core/rxjs-interop'
import { MatAutocompleteModule } from '@angular/material/autocomplete'
import { MatFormField, MatLabel } from '@angular/material/form-field'
import { MatInput } from '@angular/material/input'
import { TranslatePipe } from '@ngx-translate/core'
import { GroupSearchEntry, GroupService } from '@open-event/admin'
import { toPromise } from '@open-event/shared'
import { debounceTime, distinctUntilChanged, Subject } from 'rxjs'

@Component({
  selector: 'admin-group-select',
  templateUrl: './group-select.component.html',
  imports: [MatAutocompleteModule, MatFormField, MatInput, MatLabel, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class GroupSelectComponent {
  private service = inject(GroupService)

  readonly selectionChanged = output<GroupSearchEntry>()
  readonly query$ = new Subject<string>()

  private query = signal('')
  private dataResource = resource({
    params: this.query,
    loader: (p) => toPromise(this.service.search(p.params, 0, 10), p.abortSignal)
  })
  readonly entries = computed(() => (this.dataResource.hasValue() ? this.dataResource.value().result.content : []))

  constructor() {
    this.query$.pipe(debounceTime(300), distinctUntilChanged(), takeUntilDestroyed()).subscribe((value) => this.query.set(value.trim()))
  }
}
