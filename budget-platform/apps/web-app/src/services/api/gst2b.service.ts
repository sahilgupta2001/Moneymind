import { get, post, patch, del } from './client'

export interface Gst2bEntry {
  id: number
  supplierName: string
  gstin: string | null
  invoiceNumber: string | null
  invoiceDate: string | null
  taxableValue: number
  gstAmount: number
  matched: boolean
}

export interface Gst2bSummary {
  entries: Gst2bEntry[]
  totalItc: number
  matchedItc: number
  pendingItc: number
  pendingCount: number
}

export interface Gst2bPayload {
  supplierName: string
  gstin?: string
  invoiceNumber?: string
  invoiceDate?: string | null
  taxableValue: number
  gstAmount: number
}

export const gst2bService = {
  summary: () => get<Gst2bSummary>('/gst2b'),
  create: (payload: Gst2bPayload) => post<Gst2bEntry>('/gst2b', payload),
  setMatched: (id: number, matched: boolean) => patch<Gst2bEntry>(`/gst2b/${id}/match?matched=${matched}`),
  remove: (id: number) => del<void>(`/gst2b/${id}`),
}
