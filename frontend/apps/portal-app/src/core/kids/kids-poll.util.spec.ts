import { AppointmentAnswer, KidsPollServiceInfo } from '@open-event/portal'
import { AccountInfo } from '@open-event/core'
import { DateTime } from 'luxon'
import { getPollPeriod, isMissing, toDays, toRows, toCandidateGroups } from './kids-poll.util'

const service = (id: number, date: string, answers: Record<string, AppointmentAnswer> = {}, needed: number | null = 2): KidsPollServiceInfo => ({
  dayId: Number(date.slice(-2)),
  date,
  theme: '',
  appointmentId: id,
  start: `${date}T09:30:00`,
  finish: `${date}T10:50:00`,
  needed,
  respondUntil: null,
  ownAnswer: null,
  canAnswer: false,
  ownAssigned: false,
  ownAbsent: false,
  asked: Object.keys(answers).length > 0,
  answers: Object.entries(answers).map(([firstName, answer]) => ({
    account: { id: firstName.charCodeAt(0), externalId: '', iconUrl: '', email: '', firstName, lastName: '', language: 'de' },
    answer,
    assigned: false,
    absent: false
  }))
})

describe('kids poll', () => {
  const services = [service(1, '2027-01-10', { Kim: 'YES', Anna: 'MAYBE' }), service(2, '2027-01-10', { Kim: 'NO' }), service(3, '2027-01-17')]

  it('groups services by day', () => {
    expect(toDays(services).map((d) => d.services.map((s) => s.appointmentId))).toEqual([[1, 2], [3]])
  })

  it('shows one row per person', () => {
    expect(toRows(services).map((r) => [r.account.firstName, ...r.answers.map((a) => a?.answer)])).toEqual([
      ['Anna', 'MAYBE', undefined, undefined],
      ['Kim', 'YES', 'NO', undefined]
    ])
  })

  it('knows where helpers are missing', () => {
    expect(isMissing(services[0])).toBe(true)
    expect(isMissing(service(4, '2027-01-24', { Kim: 'YES', Anna: 'YES' }))).toBe(false)
    expect(isMissing(service(5, '2027-01-24', { Kim: 'YES' }, null))).toBe(false)
  })

  it('suggests the period that was not asked yet', () => {
    const period = (today: string) => Object.values(getPollPeriod(services, DateTime.fromISO(today)) ?? {}).map((d) => d.toISODate())
    expect(period('2027-01-01')).toEqual(['2027-01-17', '2027-01-17', '2027-01-15'])
    expect(period('2027-01-08')).toEqual(['2027-01-17', '2027-01-17', '2027-01-17'])
    expect(getPollPeriod([], DateTime.now())).toBeUndefined()
  })

  it('separates absent people unless they answered', () => {
    const person = (id: number, answer: AppointmentAnswer, absent: boolean) => ({ account: { id } as AccountInfo, answer, assigned: false, absent })
    const groups = toCandidateGroups([person(1, 'NO', true), person(2, 'OPEN', true), person(3, 'YES', true), person(4, 'OPEN', false)])
    expect(groups.map((g) => [g.label, ...g.entries.map((e) => e.account.id)])).toEqual([
      ['kids.poll.answer.YES', 3],
      ['kids.poll.answer.OPEN', 4],
      ['kids.absent.label', 2],
      ['kids.poll.answer.NO', 1]
    ])
  })
})
