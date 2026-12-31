import { NoticeCategory, NoticeKind, NoticePriceType, NoticeStatus } from '@open-event/core'

export interface NoticeSiteInfo {
  id: number
  name: string
}

export interface NoticeChangeRequest {
  siteId: number
  kind: NoticeKind
  category: NoticeCategory
  title: string
  description: string
  priceType: NoticePriceType | null
  price: number | null
  place: string
  phone: string
}

export interface NoticeAuthorInfo {
  name: string
  iconUrl: string
  since: number
}

export interface NoticeReportInfo {
  name: string
  reason: string
  created: string
}

export interface NoticeInfo extends NoticeChangeRequest {
  id: number
  siteName: string
  author: NoticeAuthorInfo | null
  own: boolean
  status: NoticeStatus
  reason: string
  created: string
  published: string | null
  expires: string | null
  reports: NoticeReportInfo[]
}

export interface NoticeAccessInfo {
  canManage: boolean
  canContact: boolean
  openRequests: number
  sites: NoticeSiteInfo[]
}
