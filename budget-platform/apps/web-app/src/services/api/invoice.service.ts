import { get, post, patch, del } from './client'

export type InvoiceStatus = 'UNPAID' | 'PAID'

export interface InvoiceItem {
  description: string
  quantity: number
  unitPrice: number
  gstRate: number
  lineTotal?: number
}

export interface Invoice {
  id: number
  invoiceNumber: string
  customerName: string
  invoiceDate: string
  dueDate: string | null
  status: InvoiceStatus
  overdue: boolean
  notes: string | null
  subtotal: number
  taxTotal: number
  total: number
  items: InvoiceItem[]
  createdAt: string
}

export interface InvoicePayload {
  customerName: string
  invoiceDate: string
  dueDate?: string | null
  notes?: string | null
  items: { description: string; quantity: number; unitPrice: number; gstRate: number }[]
}

export const invoiceService = {
  list: () => get<Invoice[]>('/invoices'),
  create: (payload: InvoicePayload) => post<Invoice>('/invoices', payload),
  setPaid: (id: number, paid: boolean) => patch<Invoice>(`/invoices/${id}/paid?paid=${paid}`),
  remove: (id: number) => del<void>(`/invoices/${id}`),
}
