import { GroupSearchEntry } from '@open-event/portal'

export type TeamState = 'MEMBER' | 'REQUESTED' | 'OPEN' | 'FULL' | 'CLOSED' | 'INACTIVE'

export function getTeamState(entry: GroupSearchEntry, requested: boolean | undefined): TeamState {
  if (entry.status !== 'ACTIVE') return 'INACTIVE'
  if (entry.member) return 'MEMBER'
  if (requested ?? entry.requested) return 'REQUESTED'
  return entry.availability
}
