import { HttpErrorResponse } from '@angular/common/http'

export function getErrorKey(error: unknown, fallback: string): string {
  return error instanceof HttpErrorResponse && error.status === 400 ? 'site.message.invalid' : fallback
}
