import { ChangeDetectionStrategy, Component, inject } from '@angular/core'
import { AudienceService } from '@open-event/admin'
import { AudienceChangeRequest, AudienceSearchRequest } from '@open-event/core'
import { map } from 'rxjs'
import { LabelAPI, LabelBoardComponent } from '../../shared/label-board/label-board.component'

@Component({
  selector: 'admin-audience',
  template: `<admin-label-board [api]="api" prefix="audience" />`,
  imports: [LabelBoardComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class AudienceComponent {
  private service = inject(AudienceService)

  readonly api: LabelAPI = {
    search: (text, page, size) => this.service.search(new AudienceSearchRequest(text), page, size).pipe(map((response) => response.result)),
    create: (name, iconUrl) => this.service.createAudience(new AudienceChangeRequest(name, iconUrl)),
    update: (id, name, iconUrl) => this.service.updateAudience(id, new AudienceChangeRequest(name, iconUrl)),
    delete: (id) => this.service.deleteAudience(id)
  }
}
