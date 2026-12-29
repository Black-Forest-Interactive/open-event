import { GroupSearchEntry } from '@open-event/portal'
import { getTeamState } from './team-state.util'

const entry = (value: Partial<GroupSearchEntry>) => ({ status: 'ACTIVE', availability: 'OPEN', member: false, requested: false, ...value }) as GroupSearchEntry

describe('getTeamState', () => {
  it('uses membership before availability', () => {
    expect(getTeamState(entry({}), undefined)).toBe('OPEN')
    expect(getTeamState(entry({ availability: 'FULL' }), undefined)).toBe('FULL')
    expect(getTeamState(entry({ availability: 'CLOSED', requested: true }), undefined)).toBe('REQUESTED')
    expect(getTeamState(entry({ availability: 'FULL', member: true }), undefined)).toBe('MEMBER')
    expect(getTeamState(entry({ status: 'ENDED', member: true }), undefined)).toBe('INACTIVE')
  })

  it('prefers the own change over the search result', () => {
    expect(getTeamState(entry({}), true)).toBe('REQUESTED')
    expect(getTeamState(entry({ requested: true }), false)).toBe('OPEN')
    expect(getTeamState(entry({ member: true }), true)).toBe('MEMBER')
  })
})
