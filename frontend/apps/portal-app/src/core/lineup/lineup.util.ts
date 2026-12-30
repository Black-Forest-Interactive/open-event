import { GroupAppointmentInfo, GroupAppointmentType, GroupLineupInfo } from '@open-event/portal'

export interface LineupEntry {
  team: GroupLineupInfo
  appointment: GroupAppointmentInfo
}

export interface LineupStaffing {
  count: number
  needed: number
}

export function getEntries(teams: GroupLineupInfo[], type: GroupAppointmentType): LineupEntry[] {
  return teams
    .flatMap((team) => team.appointments.filter((appointment) => appointment.type === type).map((appointment) => ({ team, appointment })))
    .sort((a, b) => a.appointment.start.localeCompare(b.appointment.start) || a.team.title.localeCompare(b.team.title))
}

export function getStaffing(appointment: GroupAppointmentInfo): LineupStaffing | undefined {
  if (appointment.tasks.length > 0) {
    return {
      count: appointment.tasks.reduce((sum, task) => sum + Math.min(task.confirmed, task.needed), 0),
      needed: appointment.tasks.reduce((sum, task) => sum + task.needed, 0)
    }
  }
  return appointment.needed ? { count: appointment.yes, needed: appointment.needed } : undefined
}

export function replaceAppointment(teams: GroupLineupInfo[], appointment: GroupAppointmentInfo): GroupLineupInfo[] {
  return teams.map((team) => (team.groupId === appointment.groupId ? { ...team, appointments: team.appointments.map((a) => (a.id === appointment.id ? appointment : a)) } : team))
}
