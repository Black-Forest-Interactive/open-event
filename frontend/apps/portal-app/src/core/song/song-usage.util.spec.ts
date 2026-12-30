import { getForgotten, getUsageBars, SongUsage } from './song-usage.util'

const song = (id: number, title: string, count: number, lastSung: string | null = null): SongUsage => ({ id, title, count, lastSung })

describe('getUsageBars', () => {
  it('sorts by count and compares with the most used song', () => {
    const bars = getUsageBars([song(1, 'B', 1), song(2, 'A', 4), song(3, 'C', 0), song(4, 'A', 1)])
    expect(bars.map((b) => [b.id, b.share])).toEqual([
      [2, 100],
      [4, 25],
      [1, 25]
    ])
    expect(getUsageBars([])).toEqual([])
  })
})

describe('getForgotten', () => {
  it('lists songs that were used before, oldest first', () => {
    const songs = [song(1, 'A', 0, '2026-03-01'), song(2, 'B', 0, '2025-12-24'), song(3, 'C', 0), song(4, 'D', 2, '2026-12-20')]
    expect(getForgotten(songs).map((s) => s.id)).toEqual([2, 1])
  })
})
