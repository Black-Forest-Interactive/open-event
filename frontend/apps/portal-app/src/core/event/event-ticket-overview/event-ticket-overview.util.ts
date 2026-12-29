import { EventPlaceInfo, TicketRow, toLocalDate } from '@open-event/core'
import { getBlockCapacity } from '@open-event/ui'

const MINUTE = 60_000
const MAX_COLUMNS = 12
const COLUMN_MINUTES = [5, 10, 15, 30, 60]

export interface CheckInColumn {
  start: Date
  end: Date
  amount: number
  percentage: number
}

export interface CheckInHistory {
  minutes: number
  shown: number
  earlier: number
  columns: CheckInColumn[]
}

export function getCheckInHistory(rows: TicketRow[]): CheckInHistory {
  const times = rows
    .filter((r) => r.state === 'CHECKED_IN' && r.ticket.checkedIn)
    .map((r) => toLocalDate(r.ticket.checkedIn ?? '').getTime())
    .sort((a, b) => a - b)
  if (times.length === 0) return { minutes: COLUMN_MINUTES[0], shown: 0, earlier: 0, columns: [] }

  const last = times[times.length - 1]
  const firstColumn = (minutes: number) => (Math.floor(last / (minutes * MINUTE)) - MAX_COLUMNS + 1) * minutes * MINUTE
  const recent = times.filter((t) => t >= firstColumn(COLUMN_MINUTES[COLUMN_MINUTES.length - 1]))
  const minutes = COLUMN_MINUTES.find((m) => recent[0] >= firstColumn(m)) ?? COLUMN_MINUTES[COLUMN_MINUTES.length - 1]

  const step = minutes * MINUTE
  const offset = Math.floor(recent[0] / step)
  const amounts = Array<number>(Math.floor(last / step) - offset + 1).fill(0)
  recent.forEach((t) => amounts[Math.floor(t / step) - offset]++)
  const highest = Math.max(...amounts)
  const columns = amounts.map((amount, index) => ({
    start: new Date((offset + index) * step),
    end: new Date((offset + index + 1) * step),
    amount,
    percentage: (amount / highest) * 100
  }))
  return { minutes, shown: recent.length, earlier: times.length - recent.length, columns }
}

export interface BlockOccupancy {
  id: number
  name: string
  booked: number
  capacity: number
  percentage: number
}

export interface Occupancy {
  blocks: BlockOccupancy[]
  free: number
}

export function getOccupancy(info: EventPlaceInfo | null, rows: TicketRow[]): Occupancy {
  if (!info) return { blocks: [], free: 0 }
  const places = rows.filter((r) => r.ticket.status === 'VALID').map((r) => r.ticket.place)
  const blocks = info.plan.blocks.map((block) => {
    const booked = places.filter((p) => p?.blockId === block.id).length
    const capacity = getBlockCapacity(block)
    return { id: block.id, name: block.name, booked, capacity, percentage: capacity > 0 ? Math.min(100, (booked / capacity) * 100) : 0 }
  })
  return { blocks: blocks.filter((b) => b.capacity > 0), free: places.filter((p) => p?.type === 'FREE').length }
}
