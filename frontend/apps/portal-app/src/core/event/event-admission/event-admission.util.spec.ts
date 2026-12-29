import { Ticket } from '@open-event/core'
import { getPercentage, searchTickets } from './event-admission.util'

const ticket = (id: number, name: string, participantId: number | null = 1, status: Ticket['status'] = 'VALID') => ({ id, name, participantId, status, code: `OE-T-7-000${id}` }) as Ticket

describe('event admission', () => {
  const tickets = [ticket(1, 'Kim Muster'), ticket(2, ''), ticket(3, 'Toni Beispiel', 2), ticket(4, '', 2), ticket(5, '', 1, 'CANCELED')]
  const search = (query: string) => searchTickets(tickets, query).map((t) => t.id)

  it('finds tickets by name including the unnamed ones of the same booking', () => {
    expect(search(' muster ')).toEqual([1, 2])
    expect(search('toni')).toEqual([3, 4])
  })

  it('finds tickets by code', () => {
    expect(search('oe-t-7-0002')).toEqual([2])
    expect(search('0005')).toEqual([5])
    expect(search('unbekannt')).toEqual([])
    expect(search(' ')).toEqual([])
  })

  it('calculates the percentage', () => {
    expect(getPercentage(168, 231)).toBe(73)
    expect(getPercentage(0, 0)).toBe(0)
  })
})
