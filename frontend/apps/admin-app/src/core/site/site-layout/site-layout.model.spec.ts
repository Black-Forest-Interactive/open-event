import { VenueLayoutPlan } from '@open-event/core'
import {
  addRows,
  createBlock,
  getBounds,
  getCanvasSize,
  getCapacity,
  getNextRowLabel,
  getRowLabels,
  getRows,
  getSize,
  hasRow,
  isValidBlock,
  LayoutDraftBlock,
  moveBlock,
  moveTo,
  placeBlocks,
  removeRow,
  resizeRow,
  rotateTo,
  setSeatType,
  toDraft,
  toRequest
} from './site-layout.model'

const block = (): LayoutDraftBlock => createBlock([], 'SEATED', 'Mitte')
const plan: VenueLayoutPlan = {
  layout: { id: 7, venueId: 3, name: 'Reihen', defaultLayout: true, floorUrl: 'plan.png', floorOpacity: 50, floorScale: null, floorX: null, floorY: null },
  blocks: [
    {
      id: 1,
      type: 'SEATED',
      name: 'Mitte',
      capacity: null,
      accessible: true,
      posX: 4,
      posY: 5,
      rotation: 90,
      seats: [
        { id: 11, rowLabel: 'A', seatNumber: 1, type: 'BOOKABLE', posX: null, posY: null },
        { id: 12, rowLabel: 'A', seatNumber: 2, type: 'USHER', posX: null, posY: null }
      ]
    }
  ]
}
const shape = (value: LayoutDraftBlock) => getRows(value).map((row) => `${row.label}:${row.seats.map((s) => s.seatNumber).join(',')}`)

describe('site layout model', () => {
  it('continues row labels', () => {
    expect(getRowLabels('a', 3)).toEqual(['A', 'B', 'C'])
    expect(getRowLabels('Y', 4)).toEqual(['Y', 'Z', 'AA', 'AB'])
    expect(getRowLabels('AZ', 2)).toEqual(['AZ', 'BA'])
    expect(getRowLabels('ZZ', 2)).toEqual(['ZZ', 'AAA'])
    expect(getRowLabels(' 9 ', 2)).toEqual(['9', '10'])
    expect(getRowLabels('Loge 1', 2)).toEqual([])
    expect(getRowLabels('', 2)).toEqual([])
  })

  it('adds, resizes and removes rows', () => {
    const rows = addRows(block(), ['Z', 'AA', 'B'], 2)
    expect(shape(rows)).toEqual(['B:1,2', 'Z:1,2', 'AA:1,2'])
    expect(getNextRowLabel(rows)).toBe('AB')
    expect(getNextRowLabel(block())).toBe('A')
    expect(hasRow(rows, ['A', 'B'])).toBe(true)
    expect(hasRow(rows, ['A'])).toBe(false)
    expect(shape(resizeRow(rows, 'B', 4))).toEqual(['B:1,2,3,4', 'Z:1,2', 'AA:1,2'])
    expect(shape(resizeRow(rows, 'B', 1))).toEqual(['B:1', 'Z:1,2', 'AA:1,2'])
    expect(shape(removeRow(rows, 'Z'))).toEqual(['B:1,2', 'AA:1,2'])
  })

  it('keeps ids and unknown values when saving', () => {
    const [draft] = toDraft(plan)
    const seat = draft.seats[1]
    const changed = resizeRow(setSeatType(draft, seat, 'BLOCKED'), 'A', 3)
    const request = toRequest(' Neu ', plan.layout, [changed])
    expect(request).toMatchObject({ name: 'Neu', floorUrl: 'plan.png', floorOpacity: 50 })
    expect(request.blocks[0]).toMatchObject({ id: 1, accessible: true, posX: 4, posY: 5, rotation: 90 })
    expect(request.blocks[0]).not.toHaveProperty('key')
    expect(request.blocks[0].seats.map((s) => [s.id, s.seatNumber, s.type])).toEqual([
      [11, 1, 'BOOKABLE'],
      [12, 2, 'BLOCKED'],
      [null, 3, 'BOOKABLE']
    ])
  })

  it('creates and moves blocks with stable keys', () => {
    const first = createBlock([], 'SEATED', 'A')
    const second = createBlock([first], 'STANDING', 'B')
    expect([first.key, second.key]).toEqual([0, 1])
    const moved = moveBlock([first, second], 0, 1)
    expect(moved.map((b) => b.name)).toEqual(['B', 'A'])
    expect(moveBlock(moved, 0, -1)).toBe(moved)
    expect(toDraft({ ...plan, blocks: [plan.blocks[0]] }, moved)[0].key).toBe(1)
  })

  it('counts capacity and validates blocks', () => {
    const standing = createBlock([], 'STANDING', 'Stehplätze')
    expect(isValidBlock(standing)).toBe(false)
    expect(isValidBlock({ ...standing, capacity: 1.5 })).toBe(false)
    expect(isValidBlock({ ...standing, capacity: 40 })).toBe(true)
    expect(isValidBlock({ ...block(), name: ' ' })).toBe(false)
    expect(getCapacity([...toDraft(plan), { ...standing, capacity: 40 }])).toBe(41)
  })

  it('places blocks without a position below the others', () => {
    const wide = addRows(block(), ['A'], 30)
    const fixed = { ...block(), posX: 100, posY: 200 }
    const placed = placeBlocks([fixed, wide, wide])
    const top = 200 + getSize(fixed).height + 40
    expect(placed[0]).toBe(fixed)
    expect(placed.slice(1).map((b) => [b.posX, b.posY])).toEqual([
      [40, top],
      [40, top + getSize(wide).height + 40]
    ])
    expect(placeBlocks([block(), block()]).map((b) => [b.posX, b.posY])).toEqual([
      [40, 40],
      [240, 40]
    ])
    expect(getCanvasSize(placed).width).toBe(1200)
    expect(getCanvasSize([{ ...fixed, posX: 1500 }]).width).toBe(1700)
  })

  it('moves and rotates blocks without leaving the canvas', () => {
    const wide = addRows(block(), ['A'], 10)
    const { width, height } = getSize(wide)
    expect(moveTo(wide, 104, 96, 10)).toMatchObject({ posX: 100, posY: 100 })
    expect(moveTo(wide, -50, -50)).toMatchObject({ posX: 0, posY: 0 })
    expect(moveTo(wide, 9000, 9000)).toMatchObject({ posX: 5000, posY: 5000 })
    const turned = moveTo({ ...wide, rotation: 90 }, -9000, 0)
    expect(getBounds(turned)).toMatchObject({ left: 0, width: height, height: width })
    expect(getBounds(rotateTo({ ...wide, posX: 0, posY: 0 }, 90)).top).toBe(0)
    expect(rotateTo(wide, -15).rotation).toBe(345)
    expect(rotateTo(wide, 360).rotation).toBe(0)
  })
})
