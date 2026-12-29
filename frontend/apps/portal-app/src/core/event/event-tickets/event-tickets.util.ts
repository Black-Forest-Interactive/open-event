import { Event, TicketSettings } from '@open-event/core'
import { DateTime } from 'luxon'

const EVENT_ZONE = 'Europe/Berlin'

function getStart(event: Pick<Event, 'start'>): DateTime {
  return DateTime.fromISO(event.start, { zone: EVENT_ZONE })
}

export function isTicketCancelable(event: Pick<Event, 'start'>, settings: TicketSettings, now = DateTime.now()): boolean {
  if (settings.cancelMinutes === null) return false
  return now <= getStart(event).minus({ minutes: settings.cancelMinutes })
}

export function isAdmissionRunning(event: Pick<Event, 'start' | 'finish' | 'status'>, settings: TicketSettings | undefined, now = DateTime.now()): boolean {
  if (event.status !== 'ACTIVE' || settings?.admissionMinutes == null) return false
  return now >= getStart(event).minus({ minutes: settings.admissionMinutes }) && now <= DateTime.fromISO(event.finish, { zone: EVENT_ZONE })
}

export function getAdmissionTime(event: Pick<Event, 'start'>, settings: TicketSettings | undefined): string | undefined {
  if (settings?.admissionMinutes == null) return undefined
  return getStart(event).minus({ minutes: settings.admissionMinutes }).toFormat('HH:mm')
}
