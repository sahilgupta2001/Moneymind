import { get, post, put, patch, del } from './client'

export interface Goal {
  id: number
  name: string
  targetAmount: number
  currentAmount: number
  remaining: number
  achieved: boolean
  targetDate: string | null // ISO date (yyyy-MM-dd)
  createdAt: string
  updatedAt: string
}

export interface GoalPayload {
  name: string
  targetAmount: number
  targetDate?: string | null
}

export const goalService = {
  list: () => get<Goal[]>('/goals'),

  get: (id: number) => get<Goal>(`/goals/${id}`),

  create: (payload: GoalPayload) => post<Goal>('/goals', payload),

  update: (id: number, payload: GoalPayload) => put<Goal>(`/goals/${id}`, payload),

  // Positive amount contributes toward the goal; negative withdraws (server clamps at 0).
  // If walletId is provided the wallet balance is adjusted by -amount automatically.
  contribute: (id: number, amount: number, walletId?: number) =>
    patch<Goal>(`/goals/${id}/contribute`, { amount, ...(walletId != null ? { walletId } : {}) }),

  remove: (id: number) => del<void>(`/goals/${id}`),
}
