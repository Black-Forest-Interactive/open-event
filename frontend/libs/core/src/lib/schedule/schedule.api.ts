export type ScheduleFrequency = 'WEEKLY' | 'BIWEEKLY' | 'MONTHLY'

export const SCHEDULE_FREQUENCIES: ScheduleFrequency[] = ['WEEKLY', 'BIWEEKLY', 'MONTHLY']

export interface Schedule {
  id: number
  start: string
  finish: string
  frequency: ScheduleFrequency
}

export interface ScheduleOccurrence {
  start: string
  finish: string
}

export class ScheduleChangeRequest {
  constructor(
    public start: string,
    public finish: string,
    public frequency: ScheduleFrequency
  ) {}
}
