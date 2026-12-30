import { DateTime } from 'luxon'
import { countAssigned, countPlanDays, createServiceForm, getNextSunday } from './kids.util'

const day = (iso: string) => DateTime.fromISO(iso)

describe('kids plan', () => {
  it('starts with the next sunday', () => {
    expect(getNextSunday(day('2027-01-06T12:00')).toISODate()).toBe('2027-01-10')
    expect(getNextSunday(day('2027-01-09')).toISODate()).toBe('2027-01-10')
    expect(getNextSunday(day('2027-01-10')).toISODate()).toBe('2027-01-17')
  })

  it('counts weekly days', () => {
    expect(countPlanDays(day('2027-01-10'), day('2027-01-10'))).toBe(1)
    expect(countPlanDays(day('2027-01-10'), day('2027-01-23'))).toBe(2)
    expect(countPlanDays(day('2027-03-21'), day('2027-04-04'))).toBe(3)
    expect(countPlanDays(day('2027-01-10'), day('2027-01-09'))).toBe(0)
    expect(countPlanDays(null, day('2027-01-09'))).toBe(0)
  })

  it('counts everybody who still comes', () => {
    const entry = (amount: number, declined = false) => ({ id: amount, responsibility: null, account: null, name: '', amount, declined, notified: true, absent: false })
    expect(countAssigned([entry(1), entry(3), entry(1, true)])).toBe(4)
    expect(countAssigned([])).toBe(0)
  })

  it('checks times and amount', () => {
    const valid = (start: string, finish: string, needed: number | null) => createServiceForm({ start, finish, needed }).valid
    expect(valid('09:30', '10:50', null)).toBe(true)
    expect(valid('09:30', '09:30', 2)).toBe(false)
    expect(valid('09:30', '10:50', 0)).toBe(false)
    expect(valid('09:30', '10:50', 1.5)).toBe(false)
  })
})
