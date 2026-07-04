import { get, post, put, patch, del } from './client'

export type CategoryType = 'INCOME' | 'EXPENSE'

export interface Category {
  id: number
  parentId: number | null
  name: string
  type: CategoryType
  color: string | null
  icon: string | null
  archived: boolean
  gstRate: number | null
  hsnSac: string | null
  deductionSection: string | null
  createdAt: string
  updatedAt: string
}

export interface CategoryPayload {
  name: string
  type: CategoryType
  parentId?: number | null
  color?: string | null
  icon?: string | null
  gstRate?: number | null
  hsnSac?: string | null
  deductionSection?: string | null
}

export const categoryService = {
  list: () => get<Category[]>('/categories'),

  get: (id: number) => get<Category>(`/categories/${id}`),

  create: (payload: CategoryPayload) => post<Category>('/categories', payload),

  update: (id: number, payload: CategoryPayload) => put<Category>(`/categories/${id}`, payload),

  archive: (id: number) => patch<Category>(`/categories/${id}/archive`),

  unarchive: (id: number) => patch<Category>(`/categories/${id}/unarchive`),

  remove: (id: number) => del<void>(`/categories/${id}`),
}
