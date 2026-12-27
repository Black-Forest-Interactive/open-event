export interface MenuEntry {
  key: string
  url: string
  text: string
  icon: string
  active: boolean
}

export interface MenuGroup {
  title: string
  items: MenuEntry[]
}

export interface Menu {
  groups: MenuGroup[]
  tabs: MenuEntry[]
  modules: string[]
}

export type MenuApp = 'PORTAL' | 'BACKOFFICE'

export const MAX_MENU_TABS = 4

export interface MenuLayoutItem extends MenuEntry {
  module?: string
  visible: boolean
  tab: boolean
  hideable: boolean
}

export interface MenuLayoutGroup {
  id: number
  title: string
  items: MenuLayoutItem[]
}

export interface MenuLayout {
  groups: MenuLayoutGroup[]
}

export interface MenuLayoutItemChangeRequest {
  key: string
  visible: boolean
  tab: boolean
}

export interface MenuLayoutGroupChangeRequest {
  id: number | null
  title: string
  items: MenuLayoutItemChangeRequest[]
}

export interface MenuLayoutChangeRequest {
  groups: MenuLayoutGroupChangeRequest[]
}
