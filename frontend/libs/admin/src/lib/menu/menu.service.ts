import { Injectable } from '@angular/core'
import { BaseService } from '@open-event/shared'
import { Menu, MenuApp, MenuLayout, MenuLayoutChangeRequest } from '@open-event/core'
import { Observable } from 'rxjs'

@Injectable({
  providedIn: 'root'
})
export class MenuService extends BaseService {
  constructor() {
    super('backoffice/menu')
    this.retryCount = 0
  }

  getMenu(): Observable<Menu> {
    return this.get('')
  }

  getLayout(app: MenuApp): Observable<MenuLayout> {
    return this.get(`${app}/layout`)
  }

  updateLayout(app: MenuApp, request: MenuLayoutChangeRequest): Observable<MenuLayout> {
    return this.put(`${app}/layout`, request)
  }

  resetLayout(app: MenuApp): Observable<MenuLayout> {
    return this.delete(`${app}/layout`)
  }
}
