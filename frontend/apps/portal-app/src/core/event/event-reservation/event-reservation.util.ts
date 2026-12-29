import { EventPlaceInfo, HeldPlace, SeatReservation, SeatReservationPlaceRequest } from '@open-event/core'
import { getBlockCapacity, SeatOwner } from '@open-event/ui'

const COLORS = [
  ['light-dark(#54497d, #cbc3f5)', 'light-dark(#ece9fb, #363246)'],
  ['light-dark(#a3271d, #f0a8a0)', 'light-dark(#fbe9e7, #442a28)'],
  ['light-dark(#24577e, #a5d0f6)', 'light-dark(#e4f0fb, #263746)'],
  ['light-dark(#2f6b4f, #a7dcbd)', 'light-dark(#e2f1e8, #1f3a29)'],
  ['light-dark(#8a5a00, #ead2a0)', 'light-dark(#fbefd9, #3b3220)'],
  ['light-dark(#7a3d6e, #efb7e2)', 'light-dark(#f6e6f2, #3f2a3b)']
]

export interface ReservationSummary {
  total: number
  booked: number
  reserved: number
  free: number
}

export function getOwner(reservation: SeatReservation, colorIndex: number, active: boolean): SeatOwner {
  const [color, background] = COLORS[colorIndex % COLORS.length]
  return { letter: reservation.name.trim().charAt(0).toUpperCase(), name: reservation.name, color, background, active }
}

export function assignColors(reservations: SeatReservation[], previous: Map<number, number>): Map<number, number> {
  const result = new Map(reservations.filter((r) => previous.has(r.id)).map((r) => [r.id, previous.get(r.id) ?? 0]))
  for (const reservation of reservations.filter((r) => !result.has(r.id))) {
    const used = new Set(result.values())
    let index = 0
    while (used.has(index)) index++
    result.set(reservation.id, index)
  }
  return result
}

export function toggleSeat(reservations: SeatReservation[], id: number, place: HeldPlace): SeatReservation[] {
  const owned = reservations.some((r) => r.id === id && r.places.some((p) => p.seatId === place.seatId))
  return setSeats(reservations, id, [place], !owned)
}

export function toggleRow(reservations: SeatReservation[], id: number, places: HeldPlace[]): SeatReservation[] {
  const others = new Set(reservations.filter((r) => r.id !== id).flatMap((r) => r.places.map((p) => p.seatId)))
  const own = new Set(reservations.find((r) => r.id === id)?.places.map((p) => p.seatId))
  const available = places.filter((p) => !others.has(p.seatId))
  return setSeats(reservations, id, available, !available.every((p) => own.has(p.seatId)))
}

export function setStanding(reservations: SeatReservation[], id: number, blockId: number, amount: number): SeatReservation[] {
  const standing = Array.from({ length: amount }, () => ({ blockId, seatId: null }))
  return reservations.map((r) => (r.id === id ? { ...r, places: [...r.places.filter((p) => p.seatId !== null || p.blockId !== blockId), ...standing] } : r))
}

export function countStanding(reservations: SeatReservation[], blockId: number): number {
  return reservations.flatMap((r) => r.places).filter((p) => p.seatId === null && p.blockId === blockId).length
}

export function toPlaceRequest(reservation: SeatReservation): SeatReservationPlaceRequest {
  const seatIds = reservation.places.flatMap((p) => (p.seatId === null ? [] : [p.seatId]))
  const blockIds = new Set(reservation.places.filter((p) => p.seatId === null).map((p) => p.blockId))
  return { seatIds, standing: [...blockIds].map((blockId) => ({ blockId, amount: countStanding([reservation], blockId) })) }
}

export function withoutReservations(info: EventPlaceInfo, reservations: SeatReservation[]): EventPlaceInfo {
  return {
    ...info,
    occupied: info.occupied.filter((o) => o.state !== 'RESERVED'),
    standing: info.standing.map((s) => ({ ...s, free: Math.min(s.capacity, s.free + countStanding(reservations, s.blockId)) }))
  }
}

export function getSummary(info: EventPlaceInfo, reservations: SeatReservation[]): ReservationSummary {
  const total = info.plan.blocks.reduce((sum, b) => sum + getBlockCapacity(b), 0)
  const booked = info.occupied.length + info.standing.reduce((sum, s) => sum + s.capacity - s.free, 0)
  const reserved = reservations.reduce((sum, r) => sum + r.places.length, 0)
  return { total, booked, reserved, free: Math.max(0, total - booked - reserved) }
}

function setSeats(reservations: SeatReservation[], id: number, places: HeldPlace[], add: boolean): SeatReservation[] {
  const seatIds = new Set(places.map((p) => p.seatId))
  return reservations.map((r) => {
    const others = r.places.filter((p) => p.seatId === null || !seatIds.has(p.seatId))
    return { ...r, places: add && r.id === id ? [...others, ...places] : others }
  })
}
