import { MenuLayoutItem } from '@open-event/core'
import { isSame, MenuDraftGroup, moveGroup, moveItem, stepItem, toDraft, toRequest } from './menu-layout.model'

const item = (key: string): MenuLayoutItem => ({ key, url: `/${key}`, text: key, icon: '', active: true, visible: true, tab: false, hideable: true })
const groups = (): MenuDraftGroup[] =>
  toDraft({
    groups: [
      { id: 1, title: 'a', items: [item('a1'), item('a2')] },
      { id: 2, title: 'b', items: [] },
      { id: 3, title: 'c', items: [item('c1')] }
    ]
  })
const keys = (value: MenuDraftGroup[]) => value.map((g) => g.items.map((i) => i.key))

describe('menu layout model', () => {
  it('moves items within and between groups without changing the source', () => {
    const source = groups()
    expect(keys(moveItem(source, 0, 0, 0, 1))).toEqual([['a2', 'a1'], [], ['c1']])
    expect(keys(moveItem(source, 0, 0, 2, 1))).toEqual([['a2'], [], ['c1', 'a1']])
    expect(keys(source)).toEqual([['a1', 'a2'], [], ['c1']])
  })

  it('steps across group borders and stops at the ends', () => {
    expect(keys(stepItem(groups(), 0, 0, 1))).toEqual([['a2', 'a1'], [], ['c1']])
    expect(keys(stepItem(groups(), 0, 1, 1))).toEqual([['a1'], ['a2'], ['c1']])
    expect(keys(stepItem(groups(), 2, 0, -1))).toEqual([['a1', 'a2'], ['c1'], []])
    expect(keys(stepItem(groups(), 0, 0, -1))).toEqual([['a1', 'a2'], [], ['c1']])
    expect(keys(stepItem(groups(), 2, 0, 1))).toEqual([['a1', 'a2'], [], ['c1']])
  })

  it('moves groups', () => {
    expect(moveGroup(groups(), 0, 2).map((g) => g.id)).toEqual([2, 3, 1])
    expect(moveGroup(groups(), 0, -1).map((g) => g.id)).toEqual([1, 2, 3])
  })

  it('detects changes and creates the request', () => {
    expect(isSame(groups(), groups())).toBe(true)
    expect(isSame(groups(), moveGroup(groups(), 0, 1))).toBe(false)
    expect(toRequest([{ uid: 'new', id: null, title: ' New ', items: [item('a1')] }])).toEqual({ groups: [{ id: null, title: 'New', items: [{ key: 'a1', visible: true, tab: false }] }] })
  })
})
