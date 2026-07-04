import { get, post, put, del } from './client'

export type BudgetPeriod = 'WEEKLY' | 'MONTHLY' | 'YEARLY'

export interface Budget {
  id: number
  categoryId: number
  categoryName: string | null
  period: BudgetPeriod
  amount: number
  spent: number
  remaining: number
  periodStart: string // ISO date
  periodEnd: string // ISO date
}

export interface BudgetPayload {
  categoryId: number
  amount: number
  period: BudgetPeriod
}

export const budgetService = {
  list: () => get<Budget[]>('/budgets'),

  get: (id: number) => get<Budget>(`/budgets/${id}`),

  create: (payload: BudgetPayload) => post<Budget>('/budgets', payload),

  update: (id: number, payload: BudgetPayload) => put<Budget>(`/budgets/${id}`, payload),

  remove: (id: number) => del<void>(`/budgets/${id}`),
}
