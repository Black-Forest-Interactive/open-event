export type PublicAppointmentAnswer = 'OPEN' | 'YES' | 'MAYBE' | 'NO'

export interface PublicReference {
  id: number
  title: string
  url: string
}

export interface PublicProgramItem {
  id: number
  title: string
  time: string
  preparation: boolean
  song: boolean
  minutes: number | null
  key: string | null
  who: string
  note: string
  technique: string
  author: string | null
  meter: string | null
  tempo: number | null
  references: PublicReference[]
}

export interface PublicProgram {
  title: string
  theme: string
  start: string
  finish: string
  minutes: number
  items: PublicProgramItem[]
}

export interface PublicAppointment {
  title: string
  message: string
  start: string
  finish: string
  place: string
  groupTitle: string
  status: 'ACTIVE' | 'CANCELED'
  respondUntil: string | null
  maybeAllowed: boolean
  answer: PublicAppointmentAnswer
  tasks: string[]
  canAnswer: boolean
  program: PublicProgram | null
}
