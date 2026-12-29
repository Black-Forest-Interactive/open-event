import { getAdmissionOptions, getCancelOptions, getMaxOptions, toTicketSettings } from '@open-event/ui'

const cancel = 'event.form.tickets.cancel'
const admission = 'event.form.tickets.admission'

jest.mock('keycloak-js', () => ({}))
jest.mock('keycloak-angular', () => ({ createAuthGuard: () => () => true }))

describe('ticket settings', () => {
  it('describes the times before the start', () => {
    expect(getCancelOptions(0).map((o) => [o.value, o.key, o.count])).toEqual([
      [0, `${cancel}.start`, 0],
      [120, `${cancel}.hours`, 2],
      [1440, `${cancel}.hours`, 24],
      [null, `${cancel}.none`, 0]
    ])
    expect(getAdmissionOptions(null).map((o) => o.key)).toEqual([`${admission}.none`, `${admission}.minutes`, `${admission}.minutes`, `${admission}.hour`])
  })

  it('describes the limit per registration', () => {
    const max = 'event.form.tickets.max'
    expect(getMaxOptions(4).map((o) => o.value)).toEqual([1, 2, 4, 6, 8, null])
    expect(getMaxOptions(null).map((o) => o.key)).toEqual([`${max}.one`, ...Array(4).fill(`${max}.more`), `${max}.none`])
    expect(getMaxOptions(3).at(-1)).toEqual({ value: 3, key: `${max}.more`, count: 3 })
  })

  it('keeps a stored value which is not part of the list', () => {
    expect(getCancelOptions(90).at(-1)).toEqual({ value: 90, key: `${cancel}.minutes`, count: 90 })
    expect(getAdmissionOptions(45)).toHaveLength(5)
  })

  it('is only sent with enabled tickets', () => {
    const ticketSettings = { waitingList: false, cancelMinutes: null, admissionMinutes: 30, maxPerRegistration: 4 }
    expect(toTicketSettings({ ticketsEnabled: true, ticketSettings })).toBe(ticketSettings)
    expect(toTicketSettings({ ticketsEnabled: false, ticketSettings })).toBeNull()
  })
})
