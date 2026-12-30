export interface Absence {
  id: number
  accountId: number
  start: string
  finish: string
  note: string
}

export interface AbsenceChangeRequest {
  start: string
  finish: string
  note: string
}
