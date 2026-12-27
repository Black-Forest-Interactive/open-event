import { VenueLayoutSeatType } from '@open-event/core'

export const SEAT_ICONS: Record<VenueLayoutSeatType, string> = { BOOKABLE: 'event_seat', WHEELCHAIR: 'accessible', USHER: 'badge', BLOCKED: 'block' }

export const SEAT_COLORS: Record<VenueLayoutSeatType, string> = {
  BOOKABLE: 'bg-primary text-on-primary',
  WHEELCHAIR: 'bg-tertiary-container text-on-tertiary-container',
  USHER: 'border border-outline text-on-surface',
  BLOCKED: 'bg-surface-container-highest text-on-surface-variant'
}
