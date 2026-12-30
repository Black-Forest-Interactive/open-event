export interface SongUsage {
  id: number
  title: string
  count: number
  lastSung: string | null
}

export interface SongUsageBar extends SongUsage {
  share: number
}

export function getUsageBars(songs: SongUsage[]): SongUsageBar[] {
  const used = songs.filter((song) => song.count > 0).sort((a, b) => b.count - a.count || a.title.localeCompare(b.title))
  const max = used[0]?.count ?? 0
  return used.map((song) => ({ ...song, share: Math.round((song.count / max) * 100) }))
}

export function getForgotten(songs: SongUsage[]): SongUsage[] {
  return songs.filter((song) => song.count === 0 && !!song.lastSung).sort((a, b) => (a.lastSung ?? '').localeCompare(b.lastSung ?? '') || a.title.localeCompare(b.title))
}
