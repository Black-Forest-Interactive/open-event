import { Reference, ReferenceChangeRequest } from '@open-event/core'
import { GroupService, KidsService } from '@open-event/portal'
import { map, Observable } from 'rxjs'

export interface ReferenceSource {
  load(): Observable<Reference[]>
  add(request: ReferenceChangeRequest): Observable<Reference>
  update(id: number, request: ReferenceChangeRequest): Observable<Reference>
  remove(id: number): Observable<Reference>
  sort(ids: number[]): Observable<Reference[]>
}

export function toGroupSource(service: GroupService, groupId: number): ReferenceSource {
  return {
    load: () => service.getReferences(groupId),
    add: (request) => service.addReference(groupId, request),
    update: (id, request) => service.updateReference(groupId, id, request),
    remove: (id) => service.removeReference(groupId, id),
    sort: (ids) => service.sortReferences(groupId, ids)
  }
}

export function toDaySource(service: KidsService, groupId: number, dayId: number): ReferenceSource {
  return {
    load: () => service.getDay(groupId, dayId).pipe(map((day) => day.references)),
    add: (request) => service.addReference(groupId, dayId, request),
    update: (id, request) => service.updateReference(groupId, dayId, id, request),
    remove: (id) => service.removeReference(groupId, dayId, id),
    sort: (ids) => service.sortReferences(groupId, dayId, ids)
  }
}
