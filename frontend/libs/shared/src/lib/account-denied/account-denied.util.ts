import { HttpErrorResponse } from '@angular/common/http'

export type AccountDeniedCode = 'EMAIL_NOT_VERIFIED' | 'ACCOUNT_DISABLED'

const CODES: AccountDeniedCode[] = ['EMAIL_NOT_VERIFIED', 'ACCOUNT_DISABLED']

export function getDeniedCode(error: unknown): AccountDeniedCode | undefined {
  const response = error instanceof HttpErrorResponse ? error : (error as { cause?: unknown } | undefined)?.cause
  if (!(response instanceof HttpErrorResponse) || response.status !== 403) return undefined
  return CODES.find((code) => code === response.error?.code)
}
