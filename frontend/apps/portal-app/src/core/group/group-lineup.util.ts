import { GroupAppointmentInfo, GroupAppointmentPersonInfo, GroupAssignmentChangeRequest } from '@open-event/portal'

export type LineupSelection = Record<number, number[]>

export function getLineupPeople(appointment: GroupAppointmentInfo): GroupAppointmentPersonInfo[] {
  const people = [...appointment.tasks.flatMap((task) => task.people), ...appointment.unassigned]
  return [...new Map(people.map((person) => [person.account.id, person])).values()]
}

export function getSelection(appointment: GroupAppointmentInfo): LineupSelection {
  const selection: LineupSelection = {}
  for (const task of appointment.tasks) {
    for (const person of task.people) selection[person.account.id] = [...(selection[person.account.id] ?? []), task.responsibility.id]
  }
  return selection
}

export function getChanges(before: LineupSelection, after: LineupSelection): GroupAssignmentChangeRequest[] {
  return Object.entries(after)
    .map(([accountId, responsibilityIds]) => ({ accountId: Number(accountId), responsibilityIds }))
    .filter(({ accountId, responsibilityIds }) => {
      const existing = before[accountId] ?? []
      return existing.length !== responsibilityIds.length || responsibilityIds.some((id) => !existing.includes(id))
    })
}
