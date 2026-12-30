import { KidsMusicDayInfo, KidsMusicInfo, KidsMusicUsageInfo, SongInfo } from '@open-event/portal'
import { filterSongs } from '../song/song.util'

export function getSuggestions(songs: SongInfo[], music: KidsMusicInfo, day: KidsMusicDayInfo, query: string): SongInfo[] {
  const chosen = new Set(day.songs.map((song) => song.id))
  const usage = new Map(music.usage.map((entry) => [entry.songId, entry.count + 1]))
  return filterSongs(songs, query)
    .filter((song) => song.siteId === music.site.id && !chosen.has(song.id))
    .sort((a, b) => (usage.get(b.id) ?? 0) - (usage.get(a.id) ?? 0) || a.title.localeCompare(b.title))
}

export function toSongUsage(usage: KidsMusicUsageInfo[]) {
  return usage.map(({ songId, title, count, lastSung }) => ({ id: songId, title, count, lastSung }))
}
