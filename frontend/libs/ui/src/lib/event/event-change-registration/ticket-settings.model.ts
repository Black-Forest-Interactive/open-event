import { TicketSettings } from '@open-event/core'

export const DEFAULT_TICKET_SETTINGS: TicketSettings = { waitingList: true, cancelMinutes: 0, admissionMinutes: null, maxPerRegistration: 4 }

export interface TicketOption {
  value: number | null
  key: string
  count: number
}

const CANCEL_MINUTES = [0, 120, 1440, null]
const ADMISSION_MINUTES = [null, 15, 30, 60]
const MAX_PER_REGISTRATION = [1, 2, 4, 6, 8, null]

export function toTicketSettings(value: { ticketsEnabled: boolean; ticketSettings: TicketSettings }): TicketSettings | null {
  return value.ticketsEnabled ? value.ticketSettings : null
}

export function getCancelOptions(current: number | null): TicketOption[] {
  return toOptions(CANCEL_MINUTES, current, 'event.form.tickets.cancel')
}

export function getAdmissionOptions(current: number | null): TicketOption[] {
  return toOptions(ADMISSION_MINUTES, current, 'event.form.tickets.admission')
}

export function getMaxOptions(current: number | null): TicketOption[] {
  const values = MAX_PER_REGISTRATION.includes(current) ? MAX_PER_REGISTRATION : [...MAX_PER_REGISTRATION, current]
  return values.map((value) => ({ value, key: 'event.form.tickets.max.' + (value === null ? 'none' : value === 1 ? 'one' : 'more'), count: value ?? 0 }))
}

function toOptions(values: (number | null)[], current: number | null, prefix: string): TicketOption[] {
  const all = values.includes(current) ? values : [...values, current]
  return all.map((value) => (value === null ? { value, key: `${prefix}.none`, count: 0 } : { value, ...toTime(value, prefix) }))
}

function toTime(minutes: number, prefix: string): { key: string; count: number } {
  if (minutes === 0) return { key: `${prefix}.start`, count: 0 }
  if (minutes % 60 !== 0) return { key: `${prefix}.minutes`, count: minutes }
  const hours = minutes / 60
  return { key: hours === 1 ? `${prefix}.hour` : `${prefix}.hours`, count: hours }
}
