import { PublicAppointmentAnswer } from '../appointment/appointment.api'

export interface PublicKidsPollService {
  appointmentId: number
  dayId: number
  theme: string
  start: string
  finish: string
  needed: number | null
  accepted: number
  respondUntil: string | null
  answer: PublicAppointmentAnswer | null
  absent: boolean
  assigned: boolean
  task: string | null
  canAnswer: boolean
}

export interface PublicKidsPoll {
  title: string
  services: PublicKidsPollService[]
}
