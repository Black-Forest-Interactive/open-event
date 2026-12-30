import { KidsMusicDayInfo, KidsMusicInfo, SongInfo } from '@open-event/portal'
import { getSuggestions } from './kids-music.util'

const song = (id: number, title: string, siteId = 1) => ({ id, title, siteId, author: '', key: null, tags: [] }) as unknown as SongInfo
const music = {
  site: { id: 1, name: '' },
  usage: [
    { songId: 3, title: 'C', count: 0, lastSung: '2026-01-04' },
    { songId: 4, title: 'D', count: 2, lastSung: '2026-12-20' }
  ]
} as unknown as KidsMusicInfo
const day = { date: '2027-01-10', songs: [{ id: 1 }], text: '' } as unknown as KidsMusicDayInfo

describe('getSuggestions', () => {
  it('starts with the songs the kids know and leaves out the chosen ones', () => {
    const songs = [song(1, 'A'), song(2, 'B'), song(3, 'C'), song(4, 'D'), song(5, 'E', 2)]
    expect(getSuggestions(songs, music, day, '').map((s) => s.id)).toEqual([4, 3, 2])
    expect(getSuggestions(songs, music, day, 'b').map((s) => s.id)).toEqual([2])
  })
})
