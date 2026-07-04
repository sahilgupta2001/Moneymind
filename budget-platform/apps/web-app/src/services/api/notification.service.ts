import { get, post, patch, del } from './client'

export type NotificationType =
  | 'BUDGET_WARNING'
  | 'BUDGET_EXCEEDED'
  | 'GOAL_ACHIEVED'
  | 'LOW_BALANCE'
  | 'COMPLIANCE_DUE'

export interface AppNotification {
  id: number
  type: NotificationType
  title: string
  message: string
  read: boolean
  createdAt: string
}

export const notificationService = {
  list: (unreadOnly = false) =>
    get<AppNotification[]>(`/notifications${unreadOnly ? '?unreadOnly=true' : ''}`),

  unreadCount: () => get<{ count: number }>('/notifications/unread-count'),

  // Re-evaluates budgets/goals/wallets and returns the full current list.
  refresh: () => post<AppNotification[]>('/notifications/refresh'),

  markRead: (id: number) => patch<AppNotification>(`/notifications/${id}/read`),

  markAllRead: () => patch<{ updated: number }>('/notifications/read-all'),

  remove: (id: number) => del<void>(`/notifications/${id}`),
}
