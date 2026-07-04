import { get, post, put, del } from './client'

export type TransactionType = 'INCOME' | 'EXPENSE' | 'TRANSFER'
export type RecurrenceFrequency = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'YEARLY'

export interface RecurringTransaction {
  id: number
  type: TransactionType
  walletId: number
  walletName: string | null
  toWalletId: number | null
  toWalletName: string | null
  categoryId: number | null
  categoryName: string | null
  amount: number
  description: string | null
  frequency: RecurrenceFrequency
  intervalCount: number
  startDate: string // yyyy-MM-dd
  nextRunDate: string
  endDate: string | null
  active: boolean
  createdAt: string
}

export interface RecurringPayload {
  type: TransactionType
  walletId: number
  toWalletId?: number | null
  categoryId?: number | null
  amount: number
  description?: string | null
  frequency: RecurrenceFrequency
  intervalCount?: number
  startDate: string
  endDate?: string | null
}

export const recurringService = {
  list: () => get<RecurringTransaction[]>('/recurring'),

  create: (payload: RecurringPayload) => post<RecurringTransaction>('/recurring', payload),

  update: (id: number, payload: RecurringPayload) =>
    put<RecurringTransaction>(`/recurring/${id}`, payload),

  remove: (id: number) => del<void>(`/recurring/${id}`),

  // Generate any due transactions now; returns how many were created.
  run: () => post<{ generated: number }>('/recurring/run'),
}
