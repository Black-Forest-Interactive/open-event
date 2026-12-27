import { Injectable } from '@angular/core'
import { BaseService } from '@open-event/shared'
import { Menu } from '@open-event/core'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class MenuService extends BaseService {
  constructor() {
    super('portal/menu')
    this.retryCount = 1
  }

  getMenu(): Observable<Menu> {
    return this.get('')
  }
}
