import { Injectable } from '@angular/core'
import { HttpParams } from '@angular/common/http'
import { BaseService, Page } from '@open-event/shared'
import { Group } from '@open-event/core'
import { Observable } from 'rxjs'

export type GroupSearchEntry = Pick<Group, 'id' | 'title'> & { siteId?: number | null }

@Injectable({
  providedIn: 'root'
})
export class GroupService extends BaseService {
  constructor() {
    super('backoffice/group')
    this.retryCount = 0
  }

  search(fullTextSearch: string, page: number, size: number): Observable<{ result: Page<GroupSearchEntry> }> {
    return this.post('search', { fullTextSearch }, new HttpParams().set('page', page).set('size', size))
  }
}
