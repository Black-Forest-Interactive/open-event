import { GroupAppointmentInfo, GroupLineupInfo } from '@open-event/portal'
import { getEntries, getStaffing, replaceAppointment } from './lineup.util'

const appointment = (id: number, start: string, value: Partial<GroupAppointmentInfo> = {}) =>
  ({ id, groupId: 1, start, type: 'SERVICE', tasks: [], needed: null, yes: 0, ...value }) as unknown as GroupAppointmentInfo
const team = (groupId: number, title: string, appointments: GroupAppointmentInfo[]) => ({ groupId, title, appointments }) as unknown as GroupLineupInfo
const task = (confirmed: number, needed: number) => ({ confirmed, needed }) as GroupAppointmentInfo['tasks'][number]

describe('getEntries', () => {
  it('sorts the appointments of all teams by start and title', () => {
    const teams = [
      team(1, 'Jugendband', [appointment(1, '2027-01-17T11:15:00'), appointment(2, '2027-01-10T09:30:00')]),
      team(2, 'Band', [appointment(3, '2027-01-10T09:30:00'), appointment(4, '2027-01-08T19:30:00', { type: 'REHEARSAL' })])
    ]
    expect(getEntries(teams, 'SERVICE').map((e) => e.appointment.id)).toEqual([3, 2, 1])
    expect(getEntries(teams, 'REHEARSAL').map((e) => e.team.title)).toEqual(['Band'])
  })
})

describe('getStaffing', () => {
  it('does not let one task make up for another', () => {
    expect(getStaffing(appointment(1, '', { tasks: [task(3, 1), task(0, 2)] }))).toEqual({ count: 1, needed: 3 })
  })

  it('uses the wanted helpers without tasks', () => {
    expect(getStaffing(appointment(1, '', { needed: 4, yes: 2 }))).toEqual({ count: 2, needed: 4 })
    expect(getStaffing(appointment(1, '', { yes: 2 }))).toBeUndefined()
  })
})

describe('replaceAppointment', () => {
  it('changes only the matching appointment', () => {
    const teams = [team(1, 'Band', [appointment(1, 'a'), appointment(2, 'b')]), team(2, 'Technik', [appointment(3, 'c')])]
    expect(replaceAppointment(teams, appointment(2, 'x')).flatMap((t) => t.appointments.map((a) => a.start))).toEqual(['a', 'x', 'c'])
  })
})
