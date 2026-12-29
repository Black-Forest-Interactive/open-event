import { LayoutCapacity, SeatSelection, VenueLayout } from '@open-event/core'
import { EventLocationValue, getVenue } from '../event-change-location/event-change-location.model'

export type RegistrationMode = 'open' | 'enabled' | 'places'

export interface SeatSelectionValue {
  maxGuestAmount: number
  ticketsEnabled: boolean
  seatSelection: SeatSelection
}

export function getLayouts(location: EventLocationValue | undefined): VenueLayout[] {
  return (location && getVenue(location)?.layouts) ?? []
}

export function getCapacity(location: EventLocationValue | undefined): LayoutCapacity | undefined {
  return location && getVenue(location)?.capacities.find((c) => c.layoutId === location.layoutId)
}

export function getSeatSelection(location: EventLocationValue | undefined, registration: SeatSelectionValue): SeatSelection {
  const available = registration.ticketsEnabled && getLayouts(location).some((l) => l.id === location?.layoutId)
  return available ? registration.seatSelection : 'OFF'
}

export function getMode(location: EventLocationValue | undefined, registration: SeatSelectionValue): RegistrationMode {
  if (!registration.ticketsEnabled) return 'open'
  return getSeatSelection(location, registration) === 'OFF' ? 'enabled' : 'places'
}

export function isOverbooked(location: EventLocationValue | undefined, registration: SeatSelectionValue): boolean {
  const capacity = getCapacity(location)
  return getSeatSelection(location, registration) === 'REQUIRED' && !!capacity && registration.maxGuestAmount > capacity.seats + capacity.standing
}
