import { PublicKidsPollService } from '@open-event/external'
import { countOpen, toDays } from './kids-poll.util'

const service = (appointmentId: number, dayId: number, value: Partial<PublicKidsPollService> = {}) =>
  ({ appointmentId, dayId, theme: '', start: `2027-01-0${dayId}T09:30:00`, answer: 'OPEN', canAnswer: true, absent: false, ...value }) as PublicKidsPollService

describe('kids poll', () => {
  it('groups the services by day', () => {
    expect(toDays([service(1, 3), service(2, 3), service(3, 4)]).map((d) => d.services.map((s) => s.appointmentId))).toEqual([[1, 2], [3]])
  })

  it('counts only answers that are still needed', () => {
    expect(countOpen([service(1, 3), service(2, 3, { answer: 'YES' }), service(3, 4, { absent: true }), service(4, 4, { canAnswer: false }), service(5, 4, { answer: null })])).toBe(1)
  })
})
