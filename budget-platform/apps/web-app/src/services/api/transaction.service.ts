import { get, post, put, del } from './client'

export type TransactionType = 'INCOME' | 'EXPENSE' | 'TRANSFER'

export interface Transaction {
  id: number
  type: TransactionType
  walletId: number
  walletName: string | null
  toWalletId: number | null
  toWalletName: string | null
  categoryId: number | null
  categoryName: string | null
  amount: number
  toAmount: number | null // credited amount in the destination wallet's currency (cross-currency transfers)
  description: string | null
  occurredOn: string // ISO date (yyyy-MM-dd)
  gstRate: number | null
  hsnSac: string | null
  deductionSection: string | null
  businessExpense: boolean
  tdsAmount: number | null
  createdAt: string
}

export interface TransactionPayload {
  type: TransactionType
  walletId: number
  toWalletId?: number | null
  categoryId?: number | null
  amount: number
  description?: string | null
  occurredOn?: string | null
  gstRate?: number | null
  hsnSac?: string | null
  deductionSection?: string | null
  businessExpense?: boolean
  tdsAmount?: number | null
}

export interface TransactionFilters {
  walletId?: number
  categoryId?: number
  type?: TransactionType
  from?: string
  to?: string
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  last: boolean
}

function toQuery(filters: TransactionFilters, page: number, size: number): string {
  const params = new URLSearchParams()
  if (filters.walletId != null) params.set('walletId', String(filters.walletId))
  if (filters.categoryId != null) params.set('categoryId', String(filters.categoryId))
  if (filters.type) params.set('type', filters.type)
  if (filters.from) params.set('from', filters.from)
  if (filters.to) params.set('to', filters.to)
  params.set('page', String(page))
  params.set('size', String(size))
  return `?${params.toString()}`
}

export const transactionService = {
  list: (filters: TransactionFilters = {}, page = 0, size = 20) =>
    get<PageResponse<Transaction>>(`/transactions${toQuery(filters, page, size)}`),

  get: (id: number) => get<Transaction>(`/transactions/${id}`),

  create: (payload: TransactionPayload) => post<Transaction>('/transactions', payload),

  update: (id: number, payload: TransactionPayload) => put<Transaction>(`/transactions/${id}`, payload),

  remove: (id: number) => del<void>(`/transactions/${id}`),
}
