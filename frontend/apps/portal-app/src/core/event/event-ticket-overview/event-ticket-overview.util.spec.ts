import { EventPlaceInfo, getTicketRows, getTicketStatistic, Participant, Ticket, toLocalDate } from '@open-event/core'
import { toCsv } from '@open-event/shared'
import { DateTime } from 'luxon'
import { isAdmissionRunning } from '../event-tickets/event-tickets.util'
import { getCheckInHistory, getOccupancy } from './event-ticket-overview.util'

jest.mock('keycloak-js', () => ({}))
jest.mock('keycloak-angular', () => ({ createAuthGuard: () => () => true }))

const ticket = (id: number, status: Ticket['status'], checkedIn: string | null = null, participantId: number | null = 1) => ({ id, status, checkedIn, participantId }) as Ticket
const participant = (id: number, size: number, waitingList: boolean) => ({ id, size, waitingList, author: { name: `Person ${id}` } }) as Participant

describe('event ticket overview', () => {
  const participants = [participant(1, 3, false), participant(2, 2, true), participant(3, 4, true)]
  const rows = getTicketRows([ticket(1, 'VALID', '2027-07-10T16:00:00'), ticket(2, 'VALID'), ticket(3, 'CANCELED', null, null), ticket(4, 'REVOKED')], participants)

  it('reads timestamps without zone as UTC', () => {
    expect(toLocalDate('2027-07-10T16:00:00').toISOString()).toBe('2027-07-10T16:00:00.000Z')
    expect(toLocalDate('2027-07-10T16:00:00Z').toISOString()).toBe('2027-07-10T16:00:00.000Z')
  })

  it('derives state and booker', () => {
    expect(rows.map((r) => r.state)).toEqual(['CHECKED_IN', 'VALID', 'CANCELED', 'REVOKED'])
    expect(rows.map((r) => r.bookedBy?.name)).toEqual(['Person 1', 'Person 1', undefined, 'Person 1'])
  })

  it('counts tickets and waiting people', () => {
    expect(getTicketStatistic(rows, participants)).toEqual({ issued: 2, checkedIn: 1, open: 1, canceled: 1, revoked: 1, waiting: 6 })
  })

  it('counts the booked places of each block', () => {
    const seats = (...types: string[]) => types.map((type, id) => ({ id, type }))
    const info = {
      plan: {
        blocks: [
          { id: 1, type: 'SEATED', name: 'Mitte', seats: seats('BOOKABLE', 'WHEELCHAIR', 'USHER', 'BLOCKED', 'BOOKABLE', 'BOOKABLE') },
          { id: 2, type: 'STANDING', name: 'Hinten', capacity: 5, seats: [] }
        ]
      }
    } as unknown as EventPlaceInfo
    const place = (type: string, blockId: number | null, status = 'VALID') => ({ status, participantId: 1, checkedIn: null, place: { type, blockId, label: '' } }) as Ticket
    const booked = getTicketRows([place('SEAT', 1), place('WHEELCHAIR', 1), place('SEAT', 1, 'CANCELED'), place('STANDING', 2), place('FREE', null)], participants)
    expect(getOccupancy(info, booked)).toEqual({
      blocks: [
        { id: 1, name: 'Mitte', booked: 2, capacity: 4, percentage: 50 },
        { id: 2, name: 'Hinten', booked: 1, capacity: 5, percentage: 20 }
      ],
      free: 1
    })
    expect(getOccupancy(null, booked)).toEqual({ blocks: [], free: 0 })
  })

  it('groups check-ins by time', () => {
    const history = (...times: string[]) =>
      getCheckInHistory(
        getTicketRows(
          times.map((t, i) => ticket(i, 'VALID', `2027-07-${t}:00`)),
          participants
        )
      )
    const amounts = (h: ReturnType<typeof history>) => h.columns.map((c) => c.amount)

    const short = history('10T15:44', '10T15:30', '10T15:34', '10T15:45')
    expect([short.minutes, short.shown, short.earlier]).toEqual([5, 4, 0])
    expect(amounts(short)).toEqual([2, 0, 1, 1])
    expect(short.columns[0].start.toISOString()).toBe('2027-07-10T15:30:00.000Z')
    expect(short.columns.map((c) => c.percentage)).toEqual([100, 0, 50, 50])

    expect([history('10T15:00', '10T15:59').minutes, history('10T15:00', '10T16:00').minutes]).toEqual([5, 10])
    const long = history('03T12:00', '10T09:10', '10T15:50')
    expect([long.minutes, long.shown, long.earlier, long.columns.length]).toEqual([60, 2, 1, 7])
    expect(getCheckInHistory(rows.filter((r) => r.state !== 'CHECKED_IN')).columns).toEqual([])
  })

  it('knows when admission is running', () => {
    const event = { start: '2027-07-10T18:00:00', finish: '2027-07-10T20:00:00', status: 'ACTIVE' as const }
    const settings = { waitingList: true, cancelMinutes: 0, admissionMinutes: 30, maxPerRegistration: null }
    const at = (time: string) => DateTime.fromISO(`2027-07-10T${time}`, { zone: 'Europe/Berlin' })
    expect(['17:29', '17:30', '20:00', '20:01'].map((t) => isAdmissionRunning(event, settings, at(t)))).toEqual([false, true, true, false])
    expect(isAdmissionRunning({ ...event, status: 'CANCELED' }, settings, at('18:00'))).toBe(false)
    expect(isAdmissionRunning(event, { ...settings, admissionMinutes: null }, at('18:00'))).toBe(false)
  })

  it('escapes csv cells and defuses formulas', () => {
    expect(
      toCsv([
        ['a"b', '=1+1', '@x'],
        ['+49 711 123', '-2', '']
      ])
    ).toBe('"a""b";"\'=1+1";"\'@x"\r\n"+49 711 123";"\'-2";""')
  })
})
