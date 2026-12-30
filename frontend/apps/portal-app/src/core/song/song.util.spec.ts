import { SongInfo } from '@open-event/portal'
import { filterSongs, getTags } from './song.util'

const song = (id: number, title: string, author: string, key: string | null, tags: string[]): SongInfo => ({
  id,
  siteId: 1,
  title,
  author,
  key,
  meter: null,
  tempo: null,
  duration: null,
  tags,
  references: [],
  lastSung: null,
  canManage: false
})

const songs = [song(1, 'Morgenlied', 'Anna', 'Es', ['Kinder', 'Hymne']), song(2, 'Abendlied', 'Bert', null, ['hymne']), song(3, 'Danklied', 'Clara', 'G', ['Dank'])]

describe('song.util', () => {
  it('lists the most used tags first and ignores the case', () => {
    expect(getTags(songs)).toEqual(['Hymne', 'Dank', 'Kinder'])
    expect(getTags([])).toEqual([])
  })

  it('finds songs by title, author, key and tag', () => {
    const find = (query: string, tag?: string) => filterSongs(songs, query, tag).map((s) => s.id)
    expect(find(' ABEND ')).toEqual([2])
    expect(find('clara')).toEqual([3])
    expect(find('es')).toEqual([1])
    expect(find('dank')).toEqual([3])
    expect(find('', 'HYMNE')).toEqual([1, 2])
    expect(find('anna', 'Dank')).toEqual([])
    expect(find('')).toEqual([1, 2, 3])
  })
})
