import { GroupAppointmentInfo } from '@open-event/portal'
import { getChanges, getLineupPeople, getSelection } from './group-lineup.util'

const person = (id: number) => ({ account: { id }, answer: 'OPEN' })
const appointment = {
  tasks: [
    { responsibility: { id: 10 }, people: [person(1), person(2)] },
    { responsibility: { id: 20 }, people: [person(1)] }
  ],
  unassigned: [person(3)]
} as unknown as GroupAppointmentInfo

describe('group lineup', () => {
  it('lists every person once', () => {
    expect(getLineupPeople(appointment).map((p) => p.account.id)).toEqual([1, 2, 3])
  })

  it('collects the tasks of each person', () => {
    expect(getSelection(appointment)).toEqual({ 1: [10, 20], 2: [10] })
  })

  it('returns only changed people', () => {
    const before = getSelection(appointment)
    expect(getChanges(before, { 1: [20, 10], 2: [10], 3: [] })).toEqual([])
    expect(getChanges(before, { 1: [20], 2: [], 3: [10] })).toEqual([
      { accountId: 1, responsibilityIds: [20] },
      { accountId: 2, responsibilityIds: [] },
      { accountId: 3, responsibilityIds: [10] }
    ])
  })
})
