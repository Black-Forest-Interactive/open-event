import { AccountInfo } from '@open-event/core'
import { WorshipEntryInfo } from '@open-event/portal'
import { DateTime } from 'luxon'
import { filterPersonOptions, getCopyDate, getDue, getNextSunday, getPast, getUpcoming, toPersonOptions, toPersonRequest, toPersonValue } from './worship.util'

const entry = (id: number, start: string): WorshipEntryInfo => ({ id, siteId: 1, title: '', theme: '', start, status: 'ACTIVE', items: 0, canManage: false })
const account = (id: number, name: string, firstName = '', lastName = ''): AccountInfo => ({ id, name, firstName, lastName, email: '', iconUrl: '' })

describe('worship.util', () => {
  it('splits upcoming and past services', () => {
    const entries = [entry(1, '2026-12-13T09:30:00'), entry(2, '2026-12-20T09:30:00'), entry(3, '2026-12-27T09:30:00')]
    expect(getUpcoming(entries, '2026-12-27').map((e) => e.id)).toEqual([3])
    expect(getPast(entries, '2026-12-27').map((e) => e.id)).toEqual([2, 1])
  })

  it('finds the next sunday', () => {
    const next = (day: string) => getNextSunday(DateTime.fromISO(day)).toISODate()
    expect([next('2026-12-30'), next('2027-01-02'), next('2027-01-03')]).toEqual(['2027-01-03', '2027-01-03', '2027-01-10'])
  })

  it('suggests a date for a copy', () => {
    const today = DateTime.fromISO('2026-12-30T15:00')
    expect(getCopyDate('2027-01-06T19:00:00', today).toISODate()).toBe('2027-01-13')
    expect(getCopyDate('2026-12-06T09:30:00', today).toISODate()).toBe('2027-01-03')
  })

  it('calculates when the mail is due', () => {
    const settings = { sendDays: 3, sendTime: '18:00:00', recipients: [] }
    expect(getDue('2027-01-03T09:30:00', settings)?.toFormat('yyyy-MM-dd HH:mm')).toBe('2026-12-31 18:00')
    expect(getDue('2027-01-03T09:30:00', { ...settings, sendDays: null })).toBeUndefined()
  })

  it('finds people by name', () => {
    const options = toPersonOptions([account(1, 'mona', 'Mona', 'Muster'), account(2, 'tina')])
    expect(options.map((o) => o.name)).toEqual(['Mona Muster', 'tina'])
    expect(filterPersonOptions(options, ' MUS').map((o) => o.id)).toEqual([1])
    expect(filterPersonOptions(options, '').length).toBe(2)
  })

  it('sends either an account or a name', () => {
    expect(toPersonRequest(5, ' Predigt ', { id: 1, name: 'Mona Muster' })).toEqual({ id: 5, task: 'Predigt', accountId: 1, name: '' })
    expect(toPersonRequest(null, 'Band', ' Gast ')).toEqual({ id: null, task: 'Band', accountId: null, name: 'Gast' })
    expect(toPersonValue({ id: 1, task: 'Band', accountId: null, name: 'Gast' })).toBe('Gast')
    expect(toPersonValue({ id: 1, task: 'Band', accountId: 7, name: 'Mona' })).toEqual({ id: 7, name: 'Mona' })
  })
})
