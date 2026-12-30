import { AppointmentAnswer, KidsPollAnswerInfo, KidsPollServiceInfo } from '@open-event/portal'
import { AccountInfo } from '@open-event/core'
import { DateTime } from 'luxon'

const DEFAULT_ANSWER_DAYS = 14

export const POLL_ANSWERS: AppointmentAnswer[] = ['YES', 'MAYBE', 'NO']

export const POLL_ICONS: Record<AppointmentAnswer, string> = { OPEN: 'schedule', YES: 'check', MAYBE: 'help', NO: 'close' }

export interface PollDay {
  id: number
  date: string
  theme: string
  services: KidsPollServiceInfo[]
}

export interface PollRow {
  account: AccountInfo
  answers: (KidsPollAnswerInfo | undefined)[]
}

export interface CandidateGroup {
  label: string
  icon: string
  entries: KidsPollAnswerInfo[]
}

const CANDIDATE_ORDER: (AppointmentAnswer | 'ABSENT')[] = ['YES', 'MAYBE', 'OPEN', 'ABSENT', 'NO']

export function toCandidateGroups(candidates: KidsPollAnswerInfo[]): CandidateGroup[] {
  return CANDIDATE_ORDER.map((key) => ({
    label: key === 'ABSENT' ? 'kids.absent.label' : `kids.poll.answer.${key}`,
    icon: key === 'ABSENT' ? 'event_busy' : POLL_ICONS[key],
    entries: candidates.filter((c) => (c.answer === 'OPEN' && c.absent ? 'ABSENT' : c.answer) === key)
  })).filter((group) => group.entries.length > 0)
}

export function getTime(service: KidsPollServiceInfo): string {
  return DateTime.fromISO(service.start).toFormat('HH:mm')
}

export function countAnswers(service: KidsPollServiceInfo, answer: AppointmentAnswer): number {
  return service.answers.filter((a) => a.answer === answer).length
}

export function isMissing(service: KidsPollServiceInfo): boolean {
  return countAnswers(service, 'YES') < (service.needed ?? 1)
}

export function toDays(services: KidsPollServiceInfo[]): PollDay[] {
  const days = new Map<number, PollDay>()
  for (const service of services) {
    const day = days.get(service.dayId) ?? { id: service.dayId, date: service.date, theme: service.theme, services: [] }
    day.services.push(service)
    days.set(service.dayId, day)
  }
  return [...days.values()]
}

export function toRows(services: KidsPollServiceInfo[]): PollRow[] {
  const rows = new Map<number, PollRow>()
  services.forEach((service, index) =>
    service.answers.forEach((answer) => {
      const account = answer.account
      const row = rows.get(account.id) ?? { account, answers: services.map(() => undefined) }
      row.answers[index] = answer
      rows.set(account.id, row)
    })
  )
  const name = (row: PollRow) => `${row.account.firstName} ${row.account.lastName}`
  return [...rows.values()].sort((a, b) => name(a).localeCompare(name(b)))
}

export function getPollPeriod(services: KidsPollServiceInfo[], today: DateTime): { from: DateTime; until: DateTime; respondUntil: DateTime } | undefined {
  const first = services.find((s) => !s.asked) ?? services[0]
  const last = services.at(-1)
  if (!first || !last) return undefined
  const from = DateTime.fromISO(first.date)
  return { from, until: DateTime.fromISO(last.date), respondUntil: DateTime.min(from, today.plus({ days: DEFAULT_ANSWER_DAYS })) }
}
