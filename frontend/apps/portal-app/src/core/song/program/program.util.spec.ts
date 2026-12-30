import { WorshipItemInfo } from '@open-event/portal'
import { getPreparation, getProgram, toDuration, toTime } from './program.util'

const item = (id: number, preparation: boolean): WorshipItemInfo => ({
  id,
  title: `Item ${id}`,
  time: '09:30:00',
  preparation,
  minutes: null,
  key: null,
  personId: null,
  who: '',
  ownWho: '',
  note: '',
  technique: '',
  song: null
})

describe('program.util', () => {
  it('separates preparation and program', () => {
    const items = [item(1, true), item(2, false), item(3, false)]
    expect(getPreparation(items).map((i) => i.id)).toEqual([1])
    expect(getProgram(items).map((i) => i.id)).toEqual([2, 3])
  })

  it('shortens the time', () => {
    expect(toTime('11:15:00')).toBe('11:15')
    expect(toTime('11:15')).toBe('11:15')
    expect(toTime(null)).toBe('')
  })

  it('formats the duration', () => {
    expect([0, 5, 60, 68, 125].map((m) => toDuration(m))).toEqual(['0:00', '0:05', '1:00', '1:08', '2:05'])
  })
})
