import { HttpErrorResponse } from '@angular/common/http'

export function getErrorKey(error: unknown, fallback: string, invalid = 'site.message.invalid'): string {
  return error instanceof HttpErrorResponse && error.status === 400 ? invalid : fallback
}
