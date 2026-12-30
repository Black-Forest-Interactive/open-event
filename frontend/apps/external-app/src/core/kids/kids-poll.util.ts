import { PublicKidsPollService } from '@open-event/external'

export interface PollDay {
  id: number
  start: string
  theme: string
  services: PublicKidsPollService[]
}

export function toDays(services: PublicKidsPollService[]): PollDay[] {
  const days = new Map<number, PollDay>()
  for (const service of services) {
    const day = days.get(service.dayId) ?? { id: service.dayId, start: service.start, theme: service.theme, services: [] }
    day.services.push(service)
    days.set(service.dayId, day)
  }
  return [...days.values()]
}

export function countOpen(services: PublicKidsPollService[]): number {
  return services.filter((s) => s.canAnswer && !s.absent && s.answer === 'OPEN').length
}
