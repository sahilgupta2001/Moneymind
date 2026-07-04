import { get, post, put, patch, del } from './client'

export type LoanStatus = 'OUTSTANDING' | 'PARTIAL' | 'REPAID'

export interface Loan {
  id: number
  borrower: string
  amount: number
  repaid: number
  outstanding: number
  status: LoanStatus
  lentDate: string // ISO date (yyyy-MM-dd)
  dueDate: string | null
  notes: string | null
  createdAt: string
  updatedAt: string
}

export interface LoanPayload {
  borrower: string
  amount: number
  lentDate: string
  dueDate?: string | null
  notes?: string | null
}

export const loanService = {
  list: () => get<Loan[]>('/loans'),

  get: (id: number) => get<Loan>(`/loans/${id}`),

  create: (payload: LoanPayload) => post<Loan>('/loans', payload),

  update: (id: number, payload: LoanPayload) => put<Loan>(`/loans/${id}`, payload),

  // Records a repayment toward the loan; server updates status (PARTIAL/REPAID).
  repay: (id: number, amount: number) => patch<Loan>(`/loans/${id}/repay`, { amount }),

  remove: (id: number) => del<void>(`/loans/${id}`),
}
