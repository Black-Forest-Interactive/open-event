import { ChangeDetectionStrategy, Component, inject } from '@angular/core'
import { CategoryService } from '@open-event/admin'
import { CategoryChangeRequest, CategorySearchRequest } from '@open-event/core'
import { map } from 'rxjs'
import { LabelAPI, LabelBoardComponent } from '../../shared/label-board/label-board.component'

@Component({
  selector: 'admin-category',
  template: `<admin-label-board [api]="api" [maxLength]="40" prefix="category" />`,
  imports: [LabelBoardComponent],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class CategoryComponent {
  private service = inject(CategoryService)

  readonly api: LabelAPI = {
    search: (text, page, size) => this.service.search(new CategorySearchRequest(text), page, size).pipe(map((response) => response.result)),
    create: (name, iconUrl) => this.service.createCategory(new CategoryChangeRequest(name, iconUrl)),
    update: (id, name, iconUrl) => this.service.updateCategory(id, new CategoryChangeRequest(name, iconUrl)),
    delete: (id) => this.service.deleteCategory(id)
  }
}
