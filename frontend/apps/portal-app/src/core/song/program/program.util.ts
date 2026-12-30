import { WorshipItemInfo } from '@open-event/portal'

export function getPreparation(items: WorshipItemInfo[]): WorshipItemInfo[] {
  return items.filter((i) => i.preparation)
}

export function getProgram(items: WorshipItemInfo[]): WorshipItemInfo[] {
  return items.filter((i) => !i.preparation)
}

export function toTime(value: string | null): string {
  return value?.slice(0, 5) ?? ''
}

export function toDuration(minutes: number): string {
  return `${Math.floor(minutes / 60)}:${`${minutes % 60}`.padStart(2, '0')}`
}
