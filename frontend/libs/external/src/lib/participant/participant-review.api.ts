export type PublicParticipantReviewStatus = 'OPEN' | 'ACCEPTED' | 'KNOWN' | 'REJECTED'

export interface PublicParticipantReview {
  title: string
  start: string
  finish: string
  name: string
  email: string
  size: number
  note: string
  waitingList: boolean
  status: PublicParticipantReviewStatus
  decidable: boolean
}
