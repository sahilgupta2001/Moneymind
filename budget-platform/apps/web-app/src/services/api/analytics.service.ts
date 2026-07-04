import { get } from './client'
import { TransactionType } from './transaction.service'

export interface AnalyticsSummary {
  from: string // yyyy-MM-dd
  to: string
  income: number
  expense: number
  net: number
  savingsRate: number // percent
}

export interface CategoryBreakdown {
  categoryId: number | null
  categoryName: string
  total: number
  percentage: number // share of the period total
}

export interface TrendPoint {
  month: string // yyyy-MM
  income: number
  expense: number
  net: number
}

function rangeQuery(from?: string, to?: string): string {
  const params = new URLSearchParams()
  if (from) params.set('from', from)
  if (to) params.set('to', to)
  const qs = params.toString()
  return qs ? `?${qs}` : ''
}

export const analyticsService = {
  summary: (from?: string, to?: string) =>
    get<AnalyticsSummary>(`/analytics/summary${rangeQuery(from, to)}`),

  byCategory: (type: TransactionType = 'EXPENSE', from?: string, to?: string) => {
    const params = new URLSearchParams({ type })
    if (from) params.set('from', from)
    if (to) params.set('to', to)
    return get<CategoryBreakdown[]>(`/analytics/by-category?${params.toString()}`)
  },

  trend: (months = 6) => get<TrendPoint[]>(`/analytics/trend?months=${months}`),
}
