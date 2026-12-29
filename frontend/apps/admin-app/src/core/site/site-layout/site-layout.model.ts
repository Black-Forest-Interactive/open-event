import { VenueLayout, VenueLayoutBlockChangeRequest, VenueLayoutBlockType, VenueLayoutChangeRequest, VenueLayoutPlan, VenueLayoutSeatChangeRequest, VenueLayoutSeatType } from '@open-event/core'

export interface LayoutDraftBlock extends VenueLayoutBlockChangeRequest {
  key: number
}

export interface LayoutRow {
  label: string
  seats: VenueLayoutSeatChangeRequest[]
}

export type LayoutFloor = Pick<VenueLayout, 'floorUrl' | 'floorOpacity' | 'floorScale' | 'floorX' | 'floorY'>

export interface LayoutBounds {
  left: number
  top: number
  width: number
  height: number
}

export const CANVAS_WIDTH = 1200
export const CANVAS_HEIGHT = 600
export const SEAT_STEP = 28
export const MAX_ROWS = 50
export const MAX_SEATS = 100
export const MAX_STAGE_SIZE = 2000
export const GRID = 10
const MAX_POSITION = 5000
const STAGE_SIZE = { width: 400, height: 60 }
const STAGE_TOP = 20
const GAP = 40
const LETTERS = 26
const FIRST_LETTER = 65

const byRow = (a: VenueLayoutSeatChangeRequest, b: VenueLayoutSeatChangeRequest) =>
  a.rowLabel.length - b.rowLabel.length || (a.rowLabel < b.rowLabel ? -1 : a.rowLabel > b.rowLabel ? 1 : a.seatNumber - b.seatNumber)

export function toDraft(plan: VenueLayoutPlan, previous: LayoutDraftBlock[] = []): LayoutDraftBlock[] {
  return plan.blocks.map((block, index) => ({ ...block, key: previous[index]?.key ?? index }))
}

export function toRequest(name: string, floor: LayoutFloor, blocks: LayoutDraftBlock[]): VenueLayoutChangeRequest {
  const { floorUrl, floorOpacity, floorScale, floorX, floorY } = floor
  return {
    name: name.trim(),
    floorUrl: floorUrl.trim(),
    floorOpacity,
    floorScale,
    floorX,
    floorY,
    blocks: blocks.map(({ id, type, name, capacity, accessible, posX, posY, width, height, rotation, seats }) => ({
      id,
      type,
      name: name.trim(),
      capacity,
      accessible,
      posX,
      posY,
      width,
      height,
      rotation,
      seats
    }))
  }
}

export function createBlock(blocks: LayoutDraftBlock[], type: VenueLayoutBlockType, name: string): LayoutDraftBlock {
  const key = Math.max(-1, ...blocks.map((b) => b.key)) + 1
  const block = { key, id: null, type, name, capacity: null, accessible: false, posX: null, posY: null, width: null, height: null, rotation: 0, seats: [] }
  if (type !== 'STAGE') return block
  const position = blocks.some((b) => isPlaced(b)) ? {} : { posX: (CANVAS_WIDTH - STAGE_SIZE.width) / 2, posY: STAGE_TOP }
  return { ...block, ...STAGE_SIZE, ...position }
}

export function moveBlock(blocks: LayoutDraftBlock[], index: number, step: number): LayoutDraftBlock[] {
  const target = index + step
  if (target < 0 || target >= blocks.length) return blocks
  const result = [...blocks]
  const [block] = result.splice(index, 1)
  result.splice(target, 0, block)
  return result
}

export function isValidBlock(block: LayoutDraftBlock): boolean {
  if (!block.name.trim()) return false
  return block.type !== 'STANDING' || (block.capacity !== null && Number.isInteger(block.capacity) && block.capacity >= 0)
}

export function getRows(block: LayoutDraftBlock): LayoutRow[] {
  const rows = new Map<string, VenueLayoutSeatChangeRequest[]>()
  for (const seat of [...block.seats].sort(byRow)) {
    const seats = rows.get(seat.rowLabel)
    if (seats) seats.push(seat)
    else rows.set(seat.rowLabel, [seat])
  }
  return [...rows].map(([label, seats]) => ({ label, seats }))
}

export function getRowLabels(first: string, count: number): string[] {
  const label = first.trim().toUpperCase()
  const amount = Array.from({ length: count }, (_, index) => index)
  if (/^\d{1,6}$/.test(label)) return amount.map((index) => `${Number(label) + index}`)
  if (/^[A-Z]{1,3}$/.test(label)) return amount.map((index) => toLetters(toNumber(label) + index))
  return []
}

export function getNextRowLabel(block: LayoutDraftBlock): string {
  const last = getRows(block).at(-1)
  return last ? (getRowLabels(last.label, 2)[1] ?? '') : 'A'
}

export function hasRow(block: LayoutDraftBlock, labels: string[]): boolean {
  return block.seats.some((seat) => labels.includes(seat.rowLabel))
}

export function addRows(block: LayoutDraftBlock, labels: string[], size: number): LayoutDraftBlock {
  const seats = labels.flatMap((label) => createSeats(label, 1, size))
  return { ...block, seats: [...block.seats, ...seats] }
}

export function removeRow(block: LayoutDraftBlock, label: string): LayoutDraftBlock {
  return { ...block, seats: block.seats.filter((seat) => seat.rowLabel !== label) }
}

export function resizeRow(block: LayoutDraftBlock, label: string, size: number): LayoutDraftBlock {
  const row = getRows(block).find((r) => r.label === label)?.seats ?? []
  if (size < row.length) {
    const removed = new Set(row.slice(size))
    return { ...block, seats: block.seats.filter((seat) => !removed.has(seat)) }
  }
  const next = (row.at(-1)?.seatNumber ?? 0) + 1
  return { ...block, seats: [...block.seats, ...createSeats(label, next, size - row.length)] }
}

export function getRowSizes(block: LayoutDraftBlock): number[] {
  return getRows(block).map((row) => row.seats.length)
}

export function parseRowSizes(text: string): number[] | undefined {
  if (!/^\s*\d{1,3}(\s*[-–,;\s]\s*\d{1,3})*\s*$/.test(text)) return undefined
  const sizes = (text.match(/\d+/g) ?? []).map(Number)
  return sizes.length <= MAX_ROWS && sizes.every((size) => size >= 1 && size <= MAX_SEATS) ? sizes : undefined
}

export function setRowSizes(block: LayoutDraftBlock, sizes: number[]): LayoutDraftBlock | undefined {
  const rows = getRows(block)
  const added = sizes.slice(rows.length)
  const labels = rows.length > 0 ? getRowLabels(rows[rows.length - 1].label, added.length + 1).slice(1) : getRowLabels('A', added.length)
  if (labels.length < added.length) return undefined
  const kept = rows.reduce((result, row, index) => (index < sizes.length ? resizeRow(result, row.label, sizes[index]) : removeRow(result, row.label)), block)
  return added.reduce((result, size, index) => addRows(result, [labels[index]], size), kept)
}

export function setSeatType(block: LayoutDraftBlock, seat: VenueLayoutSeatChangeRequest, type: VenueLayoutSeatType): LayoutDraftBlock {
  return { ...block, seats: block.seats.map((s) => (s === seat ? { ...s, type } : s)) }
}

export function getCapacity(blocks: LayoutDraftBlock[]): number {
  return blocks.reduce((sum, block) => sum + (block.type === 'STANDING' ? (block.capacity ?? 0) : block.seats.filter((s) => s.type === 'BOOKABLE' || s.type === 'WHEELCHAIR').length), 0)
}

export function getSize(block: LayoutDraftBlock): { width: number; height: number } {
  if (block.type === 'STANDING') return { width: 180, height: 120 }
  if (block.type === 'STAGE') return { width: block.width ?? STAGE_SIZE.width, height: block.height ?? STAGE_SIZE.height }
  const rows = getRows(block)
  const longest = Math.max(0, ...rows.map((row) => row.seats.length))
  return { width: Math.max(160, longest * SEAT_STEP + 96), height: Math.max(1, rows.length) * SEAT_STEP + 52 }
}

export function getBounds(block: LayoutDraftBlock): LayoutBounds {
  const size = getSize(block)
  const angle = (block.rotation * Math.PI) / 180
  const sin = Math.abs(Math.sin(angle))
  const cos = Math.abs(Math.cos(angle))
  const width = Math.round(size.width * cos + size.height * sin)
  const height = Math.round(size.width * sin + size.height * cos)
  return { left: Math.round((block.posX ?? 0) + (size.width - width) / 2), top: Math.round((block.posY ?? 0) + (size.height - height) / 2), width, height }
}

export function getCanvasSize(blocks: LayoutDraftBlock[]): { width: number; height: number } {
  const bounds = blocks.map((block) => getBounds(block))
  return {
    width: Math.max(CANVAS_WIDTH, ...bounds.map((b) => b.left + b.width + GAP)),
    height: Math.max(CANVAS_HEIGHT, ...bounds.map((b) => b.top + b.height + GAP))
  }
}

export function placeBlocks(blocks: LayoutDraftBlock[]): LayoutDraftBlock[] {
  const placed = blocks.filter((block) => isPlaced(block)).map((block) => getBounds(block))
  let left = GAP
  let top = Math.max(0, ...placed.map((b) => b.top + b.height)) + GAP
  let height = 0
  return blocks.map((block) => {
    if (isPlaced(block)) return block
    const bounds = getBounds({ ...block, posX: 0, posY: 0 })
    if (left > GAP && left + bounds.width + GAP > CANVAS_WIDTH) {
      left = GAP
      top += height + GAP
      height = 0
    }
    const result = { ...block, posX: left - bounds.left, posY: top - bounds.top }
    left += bounds.width + GAP
    height = Math.max(height, bounds.height)
    return result
  })
}

export function moveTo(block: LayoutDraftBlock, x: number, y: number, step = 1): LayoutDraftBlock {
  const offset = getBounds({ ...block, posX: 0, posY: 0 })
  const limit = (value: number, shift: number) => Math.min(MAX_POSITION, Math.max(0 - shift, Math.round(value / step) * step))
  return { ...block, posX: limit(x, offset.left), posY: limit(y, offset.top) }
}

export function resizeTo(block: LayoutDraftBlock, size: { width?: number; height?: number }): LayoutDraftBlock {
  const resized = { ...block, ...size }
  return isPlaced(block) ? moveTo(resized, block.posX ?? 0, block.posY ?? 0) : resized
}

export function rotateTo(block: LayoutDraftBlock, rotation: number): LayoutDraftBlock {
  return moveTo({ ...block, rotation: ((Math.round(rotation) % 360) + 360) % 360 }, block.posX ?? 0, block.posY ?? 0)
}

function isPlaced(block: LayoutDraftBlock): boolean {
  return block.posX !== null && block.posY !== null
}

function createSeats(rowLabel: string, first: number, count: number): VenueLayoutSeatChangeRequest[] {
  return Array.from({ length: count }, (_, index) => ({ id: null, rowLabel, seatNumber: first + index, type: 'BOOKABLE' as const, posX: null, posY: null }))
}

function toNumber(label: string): number {
  return [...label].reduce((value, letter) => value * LETTERS + letter.charCodeAt(0) - FIRST_LETTER + 1, 0)
}

function toLetters(value: number): string {
  let label = ''
  for (let rest = value; rest > 0; rest = Math.floor((rest - 1) / LETTERS)) label = String.fromCharCode(FIRST_LETTER + ((rest - 1) % LETTERS)) + label
  return label
}
