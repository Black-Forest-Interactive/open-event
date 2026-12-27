import { MenuLayout, MenuLayoutChangeRequest, MenuLayoutItem } from '@open-event/core'

export interface MenuDraftGroup {
  uid: string
  id: number | null
  title: string
  items: MenuLayoutItem[]
}

export function toDraft(layout: MenuLayout | undefined): MenuDraftGroup[] {
  return (layout?.groups ?? []).map((g) => ({ uid: `group-${g.id}`, id: g.id, title: g.title, items: g.items }))
}

export function toRequest(groups: MenuDraftGroup[]): MenuLayoutChangeRequest {
  return { groups: groups.map((g) => ({ id: g.id, title: g.title.trim(), items: g.items.map((i) => ({ key: i.key, visible: i.visible, tab: i.tab })) })) }
}

export function isSame(a: MenuDraftGroup[], b: MenuDraftGroup[]): boolean {
  return JSON.stringify(toRequest(a)) === JSON.stringify(toRequest(b))
}

export function moveGroup(groups: MenuDraftGroup[], from: number, to: number): MenuDraftGroup[] {
  if (to < 0 || to >= groups.length) return groups
  const result = [...groups]
  result.splice(to, 0, ...result.splice(from, 1))
  return result
}

export function moveItem(groups: MenuDraftGroup[], fromGroup: number, from: number, toGroup: number, to: number): MenuDraftGroup[] {
  const result = groups.map((g) => ({ ...g, items: [...g.items] }))
  result[toGroup].items.splice(to, 0, ...result[fromGroup].items.splice(from, 1))
  return result
}

export function stepItem(groups: MenuDraftGroup[], group: number, index: number, step: 1 | -1): MenuDraftGroup[] {
  const target = index + step
  if (target >= 0 && target < groups[group].items.length) return moveItem(groups, group, index, group, target)
  const next = group + step
  if (next < 0 || next >= groups.length) return groups
  return moveItem(groups, group, index, next, step > 0 ? 0 : groups[next].items.length)
}
