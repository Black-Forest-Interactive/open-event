import { AccountDetails, AccountInfo } from '../account/account.api'

export type ParticipantTrust = 'OPEN' | 'ACCEPTED' | 'KNOWN'

export interface Participant {
  id: number
  size: number
  note: string
  status: string
  rank: number
  waitingList: boolean
  author: AccountInfo
  timestamp: string
  trust?: ParticipantTrust
}

export class ParticipantChangeRequest {
  constructor(
    public size: number,
    public status: string
  ) {}
}

export interface ParticipantDetails {
  id: number
  size: number
  note: string
  status: string
  rank: number
  waitingList: boolean
  author: AccountDetails
  timestamp: string
  trust?: ParticipantTrust
}
