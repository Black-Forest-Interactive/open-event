import { SongInfo } from '@open-event/portal'

export function getTags(songs: SongInfo[]): string[] {
  const tags = new Map<string, { name: string; count: number }>()
  songs
    .flatMap((s) => s.tags)
    .forEach((name) => {
      const tag = tags.get(name.toLowerCase())
      tags.set(name.toLowerCase(), { name: tag?.name ?? name, count: (tag?.count ?? 0) + 1 })
    })
  return [...tags.values()].sort((a, b) => b.count - a.count || a.name.localeCompare(b.name)).map((t) => t.name)
}

export function filterSongs(songs: SongInfo[], query: string, tag?: string): SongInfo[] {
  const text = query.trim().toLowerCase()
  return songs.filter((s) => !tag || hasTag(s.tags, tag)).filter((s) => !text || [s.title, s.author, s.key ?? '', ...s.tags].some((v) => v.toLowerCase().includes(text)))
}

export function hasTag(tags: string[], tag: string): boolean {
  return tags.some((t) => t.toLowerCase() === tag.toLowerCase())
}
