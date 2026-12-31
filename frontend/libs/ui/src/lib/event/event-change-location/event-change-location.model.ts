import { EventVenueChangeRequest, EventVenueInfo, EventVenueOption, LocationChangeRequest } from '@open-event/core'
import { getSeatSelection, SeatSelectionValue } from '../event-change-registration/seat-selection.model'

export type AddressMode = 'saved' | 'new' | 'venue'

export interface EventLocationValue {
  street: string
  streetNumber: string
  zip: string
  city: string
  country: string
  additionalInfo: string
  addressMode: AddressMode
  saveAddress: boolean
  venue: EventVenueOption | null
  layoutId: number | null
  groupId: number | null
  setupMinutes: number | null
  teardownMinutes: number | null
}

export function toLocationChangeRequest(value: EventLocationValue): LocationChangeRequest {
  const address = getVenue(value)?.address ?? value
  return new LocationChangeRequest(address.street, address.streetNumber, address.zip, address.city, address.country, address.additionalInfo, 0.0, 0.0, -1)
}

export function toEventVenueChangeRequest(value: EventLocationValue, registration: SeatSelectionValue): EventVenueChangeRequest | null {
  const venue = getVenue(value)
  if (!venue) return null
  const groupId = value.groupId ?? getDefaultGroupId(venue)
  return new EventVenueChangeRequest(venue.venue.id, value.layoutId, groupId, getSeatSelection(value, registration), value.setupMinutes ?? 0, value.teardownMinutes ?? 0)
}

export function mergeVenueOptions(options: EventVenueOption[], assigned: EventVenueInfo | null | undefined): EventVenueOption[] {
  if (!assigned || options.some((o) => o.venue.id === assigned.venue.id)) return options
  const { venue, room, site, address, layout, capacity } = assigned
  return [{ venue, room, site, address, layouts: layout ? [layout] : [], capacities: capacity ? [capacity] : [], groups: [] }, ...options]
}

export function getDefaultLayoutId(option: EventVenueOption): number | null {
  return option.layouts.find((l) => l.defaultLayout)?.id ?? null
}

export function isGroupMissing(value: EventLocationValue): boolean {
  return (getVenue(value)?.groups.length ?? 0) > 1 && value.groupId === null
}

function getDefaultGroupId(option: EventVenueOption): number | null {
  return option.groups.length === 1 ? option.groups[0].id : null
}

export function getVenue(value: EventLocationValue): EventVenueOption | null {
  return value.addressMode === 'venue' ? value.venue : null
}
