import { DateTime } from 'luxon'
import { RoomBookingInfo } from '@open-event/portal'

export function findConflict(bookings: RoomBookingInfo[], start: string, finish: string, ownBookingId: number | undefined): RoomBookingInfo | undefined {
  const from = DateTime.fromISO(start)
  const to = DateTime.fromISO(finish)
  return bookings.find((b) => b.status === 'CONFIRMED' && b.id !== ownBookingId && DateTime.fromISO(b.start) < to && DateTime.fromISO(b.finish) > from)
}

export function getProgress(yes: number, needed: number): number {
  return Math.min(100, Math.round((yes / needed) * 100))
}
