import { EventPlaceInfo, SeatHold, VenueLayoutBlock, VenueLayoutSeat } from '@open-event/core'

export type PlaceMode = 'SEAT' | 'FREE' | 'STANDING'
export type SeatMark = 'free' | 'wheelchair' | 'mine' | 'taken' | 'reserved' | 'usher' | 'blocked'

export interface SeatOwner {
  letter: string
  name: string
  color: string
  background: string
  active: boolean
}

export interface SeatView {
  id: number
  name: string
  mark: SeatMark
}

export interface SeatRow {
  label: string
  seats: SeatView[]
}

export const SEAT_MARKS: SeatMark[] = ['free', 'mine', 'taken', 'reserved', 'usher', 'wheelchair', 'blocked']

export function isSelectable(mark: SeatMark): boolean {
  return mark === 'free' || mark === 'wheelchair' || mark === 'mine'
}

export function getSeatedBlocks(info: EventPlaceInfo): VenueLayoutBlock[] {
  return info.plan.blocks.filter((b) => b.type === 'SEATED' && b.seats.some((s) => isBookable(s)))
}

export function getPlaceModes(info: EventPlaceInfo): PlaceMode[] {
  const modes: PlaceMode[] = []
  if (getSeatedBlocks(info).length > 0) modes.push('SEAT')
  if (info.seatSelection === 'OPTIONAL') modes.push('FREE')
  if (info.standing.length > 0) modes.push('STANDING')
  return modes
}

export function getSeatRows(info: EventPlaceInfo, block: VenueLayoutBlock, selected: number[]): SeatRow[] {
  const occupied = new Map(info.occupied.map((o) => [o.seatId, o.state]))
  const rows = new Map<string, SeatView[]>()
  for (const seat of block.seats) {
    const view = { id: seat.id, name: getName(block, seat), mark: getMark(seat, occupied.get(seat.id), selected.includes(seat.id)) }
    rows.set(seat.rowLabel, [...(rows.get(seat.rowLabel) ?? []), view])
  }
  return [...rows].map(([label, seats]) => ({ label, seats }))
}

export function getBlockCapacity(block: VenueLayoutBlock): number {
  return block.type === 'STANDING' ? (block.capacity ?? 0) : block.seats.filter((s) => isBookable(s)).length
}

export function countFreeSeats(info: EventPlaceInfo): number {
  const occupied = new Set(info.occupied.map((o) => o.seatId))
  return getSeatedBlocks(info)
    .flatMap((b) => b.seats)
    .filter((s) => isBookable(s) && !occupied.has(s.id)).length
}

export function getSeatName(info: EventPlaceInfo, seatId: number): string {
  for (const block of info.plan.blocks) {
    const seat = block.seats.find((s) => s.id === seatId)
    if (seat) return getName(block, seat)
  }
  return ''
}

export function withoutHold(info: EventPlaceInfo, hold: SeatHold | undefined): EventPlaceInfo {
  if (!hold) return info
  const seatIds = new Set(hold.places.map((p) => p.seatId))
  const standing = (blockId: number) => hold.places.filter((p) => p.seatId === null && p.blockId === blockId).length
  return {
    ...info,
    occupied: info.occupied.filter((o) => !seatIds.has(o.seatId)),
    standing: info.standing.map((s) => ({ ...s, free: Math.min(s.capacity, s.free + standing(s.blockId)) }))
  }
}

function isBookable(seat: VenueLayoutSeat): boolean {
  return seat.type === 'BOOKABLE' || seat.type === 'WHEELCHAIR'
}

function getMark(seat: VenueLayoutSeat, state: string | undefined, selected: boolean): SeatMark {
  if (seat.type === 'USHER') return 'usher'
  if (seat.type === 'BLOCKED') return 'blocked'
  if (selected) return 'mine'
  if (state) return state === 'RESERVED' ? 'reserved' : 'taken'
  return seat.type === 'WHEELCHAIR' ? 'wheelchair' : 'free'
}

function getName(block: VenueLayoutBlock, seat: VenueLayoutSeat): string {
  const separator = /\d$/.test(seat.rowLabel) ? '/' : ''
  return `${block.name} ${seat.rowLabel}${separator}${seat.seatNumber}`
}
