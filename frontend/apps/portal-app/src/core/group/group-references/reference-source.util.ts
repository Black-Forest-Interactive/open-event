import { Reference, ReferenceChangeRequest } from '@open-event/core'
import { GroupService, KidsService, SongService } from '@open-event/portal'
import { map, Observable } from 'rxjs'

export interface ReferenceSource {
  load(): Observable<Reference[]>
  add(request: ReferenceChangeRequest): Observable<Reference>
  update(id: number, request: ReferenceChangeRequest): Observable<Reference>
  remove(id: number): Observable<Reference>
  sort(ids: number[]): Observable<Reference[]>
  publish?(id: number, published: boolean): Observable<Reference>
}

export function toGroupSource(service: GroupService, groupId: number): ReferenceSource {
  return {
    load: () => service.getReferences(groupId),
    add: (request) => service.addReference(groupId, request),
    update: (id, request) => service.updateReference(groupId, id, request),
    remove: (id) => service.removeReference(groupId, id),
    sort: (ids) => service.sortReferences(groupId, ids),
    publish: (id, published) => service.setReferencePublished(groupId, id, published)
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

export function toSongSource(service: SongService, songId: number): ReferenceSource {
  return {
    load: () => service.getSong(songId).pipe(map((song) => song.references)),
    add: (request) => service.addReference(songId, request),
    update: (id, request) => service.updateReference(songId, id, request),
    remove: (id) => service.removeReference(songId, id),
    sort: (ids) => service.sortReferences(songId, ids)
  }
}

export function toFolderSource(service: SongService, siteId: number): ReferenceSource {
  return {
    load: () => service.getSites().pipe(map((sites) => sites.find((site) => site.id === siteId)?.folders ?? [])),
    add: (request) => service.addFolder(siteId, request),
    update: (id, request) => service.updateFolder(siteId, id, request),
    remove: (id) => service.removeFolder(siteId, id),
    sort: (ids) => service.sortFolders(siteId, ids)
  }
}
