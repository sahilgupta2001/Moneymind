import { get, post, patch, del } from './client'

export type NoticeCategory = 'INCOME_TAX' | 'GST' | 'ROC' | 'OTHER'
export type NoticeStatus = 'OPEN' | 'RESPONDED' | 'CLOSED'

export interface Notice {
  id: number
  title: string
  category: NoticeCategory
  referenceNumber: string | null
  authority: string | null
  receivedDate: string | null
  dueDate: string | null
  amount: number | null
  status: NoticeStatus
  overdue: boolean
  notes: string | null
}

export interface NoticeSummary {
  notices: Notice[]
  openCount: number
  overdueCount: number
}

export interface NoticePayload {
  title: string
  category: NoticeCategory
  referenceNumber?: string | null
  authority?: string | null
  receivedDate?: string | null
  dueDate?: string | null
  amount?: number | null
  notes?: string | null
}

export const noticeService = {
  summary: () => get<NoticeSummary>('/notices'),
  create: (payload: NoticePayload) => post<Notice>('/notices', payload),
  setStatus: (id: number, status: NoticeStatus) => patch<Notice>(`/notices/${id}/status?status=${status}`),
  remove: (id: number) => del<void>(`/notices/${id}`),
}
