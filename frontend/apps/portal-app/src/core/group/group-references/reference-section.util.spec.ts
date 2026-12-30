import { move, toSections } from './reference-section.util'

const link = (id: number, section: string) => ({ id, section, title: `${id}`, url: '', description: '' })

describe('reference sections', () => {
  it('groups by section and starts with the links without one', () => {
    const sections = toSections([link(1, 'Pläne'), link(2, 'Material'), link(3, 'Pläne'), link(4, '')])
    expect(sections.map((s) => [s.name, s.references.map((r) => r.id)])).toEqual([
      ['', [4]],
      ['Pläne', [1, 3]],
      ['Material', [2]]
    ])
  })

  it('moves within the bounds', () => {
    expect(move([1, 2, 3], 0, 1)).toEqual([2, 1, 3])
    expect(move([1, 2, 3], 2, -1)).toEqual([1, 3, 2])
    expect(move([1, 2, 3], 0, -1)).toEqual([1, 2, 3])
    expect(move([1, 2, 3], 2, 1)).toEqual([1, 2, 3])
  })
})
