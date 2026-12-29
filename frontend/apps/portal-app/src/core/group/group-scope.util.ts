import { GroupType } from '@open-event/core'

export type GroupScope = 'group' | 'team'

export function getGroupScope(type: GroupType): GroupScope {
  return type === 'HOME' ? 'group' : 'team'
}
