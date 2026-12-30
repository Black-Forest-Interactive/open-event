import { FormControl, FormGroup, ValidationErrors, Validators } from '@angular/forms'
import { KidsAssignmentInfo, KidsServiceChangeRequest, KidsServiceInfo } from '@open-event/portal'
import { DateTime } from 'luxon'

export const MAX_PLAN_DAYS = 53
const MAX_NEEDED = 99

export type KidsServiceForm = FormGroup<{ start: FormControl<string>; finish: FormControl<string>; needed: FormControl<number | null> }>

export function createServiceForm(value: KidsServiceChangeRequest = { start: '10:00', finish: '11:00', needed: 2 }): KidsServiceForm {
  return new FormGroup(
    {
      start: new FormControl(value.start, { nonNullable: true, validators: Validators.required }),
      finish: new FormControl(value.finish, { nonNullable: true, validators: Validators.required }),
      needed: new FormControl(value.needed, [Validators.min(1), Validators.max(MAX_NEEDED), Validators.pattern(/^\d*$/)])
    },
    { validators: (control): ValidationErrors | null => (control.value.start && control.value.finish && control.value.finish <= control.value.start ? { endBeforeStart: true } : null) }
  )
}

export function toServiceRequest(service: KidsServiceInfo): KidsServiceChangeRequest {
  return { start: DateTime.fromISO(service.start).toFormat('HH:mm'), finish: DateTime.fromISO(service.finish).toFormat('HH:mm'), needed: service.needed }
}

export function countAssigned(assignments: KidsAssignmentInfo[]): number {
  return assignments.filter((a) => !a.declined).reduce((sum, a) => sum + a.amount, 0)
}

export function getNextSunday(today: DateTime): DateTime {
  const day = today.startOf('day')
  return day.plus({ days: 7 - (day.weekday % 7) })
}

export function countPlanDays(from: DateTime | null, until: DateTime | null): number {
  if (!from?.isValid || !until?.isValid || until < from) return 0
  return Math.floor(until.startOf('day').diff(from.startOf('day'), 'days').days / 7) + 1
}

export function hasStarted(service: KidsServiceInfo, now: DateTime): boolean {
  return DateTime.fromISO(service.start) <= now
}
