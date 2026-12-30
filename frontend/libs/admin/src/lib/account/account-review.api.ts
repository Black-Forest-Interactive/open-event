import { AccountInfo, AccountStatus } from '@open-event/core'

export const ACCOUNT_DISABLED_REASONS = ['UNKNOWN_PERSON', 'MISUSE', 'DUPLICATE', 'LEFT', 'REQUESTED', 'OTHER'] as const
export type AccountDisabledReason = (typeof ACCOUNT_DISABLED_REASONS)[number]

export class AccountDisableRequest {
  constructor(
    public reason: AccountDisabledReason,
    public note: string
  ) {}
}

export interface AccountReviewDisabledInfo {
  timestamp: string
  by: string | null
  reason: AccountDisabledReason
  note: string
}

export interface AccountReviewVisitInfo {
  site: string
  visited: string
}

export interface AccountReviewInfo {
  account: AccountInfo
  status: AccountStatus
  registered: string
  lastLogin: string | null
  withoutLogin: boolean
  groups: string[]
  knownBy: string[]
  visits: AccountReviewVisitInfo[]
  confirmed: string | null
  confirmedBy: string | null
  disabled: AccountReviewDisabledInfo | null
}
