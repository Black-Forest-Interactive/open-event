export interface CategoryStyle {
  color: string
  tint: string
  icon: string
}

const TONES = ['sport', 'cafe', 'kulinarik', 'familie', 'touren', 'glaube', 'bildung', 'spiele', 'film', 'musik', 'kreativ', 'gemeinschaft'] as const

type Tone = (typeof TONES)[number]

const CATEGORY_STYLES: Record<string, { tone: Tone; icon: string }> = {
  familie: { tone: 'familie', icon: 'family_restroom' },
  family: { tone: 'familie', icon: 'family_restroom' },
  café: { tone: 'cafe', icon: 'local_cafe' },
  kulinarik: { tone: 'kulinarik', icon: 'restaurant' },
  food: { tone: 'kulinarik', icon: 'restaurant' },
  touren: { tone: 'touren', icon: 'hiking' },
  sport: { tone: 'sport', icon: 'directions_run' },
  gemeinschaft: { tone: 'gemeinschaft', icon: 'groups' },
  glaube: { tone: 'glaube', icon: 'church' },
  bildung: { tone: 'bildung', icon: 'school' },
  film: { tone: 'film', icon: 'movie' },
  spiele: { tone: 'spiele', icon: 'casino' },
  musik: { tone: 'musik', icon: 'music_note' },
  music: { tone: 'musik', icon: 'music_note' },
  kreativ: { tone: 'kreativ', icon: 'palette' },
  // Prototyp-Aliase (kanonische 6 Keys aus dem Design)
  community: { tone: 'gemeinschaft', icon: 'groups' },
  crafts: { tone: 'kreativ', icon: 'palette' },
  outing: { tone: 'touren', icon: 'hiking' },
  games: { tone: 'spiele', icon: 'casino' },
  // Legacy-Aliase (andere Namensschemata)
  tour: { tone: 'touren', icon: 'explore' },
  führung: { tone: 'touren', icon: 'explore' },
  fuehrung: { tone: 'touren', icon: 'explore' },
  workshop: { tone: 'kreativ', icon: 'handyman' },
  contest: { tone: 'familie', icon: 'emoji_events' },
  wettbewerb: { tone: 'familie', icon: 'emoji_events' },
  talk: { tone: 'bildung', icon: 'mic' },
  vortrag: { tone: 'bildung', icon: 'mic' }
}

function hashString(value: string): number {
  let hash = 0
  for (let i = 0; i < value.length; i++) {
    hash = (hash << 5) - hash + value.charCodeAt(i)
    hash |= 0
  }
  return Math.abs(hash)
}

export function getCategoryStyle(name: string): CategoryStyle {
  const key = name.trim().toLowerCase()
  if (!key) return { color: 'var(--mat-sys-on-surface)', tint: 'var(--mat-sys-surface-container)', icon: 'event' }
  const { tone, icon } = CATEGORY_STYLES[key] ?? { tone: TONES[hashString(key) % TONES.length], icon: 'label' }
  return { color: `var(--cat-${tone})`, tint: `var(--cat-${tone}-tint)`, icon }
}
