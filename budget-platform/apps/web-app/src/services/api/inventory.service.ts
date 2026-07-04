import { get, post, del } from './client'

export interface StockItem {
  id: number
  name: string
  sku: string | null
  unit: string
  quantity: number
  unitCost: number
  value: number
}

export interface InventorySummary {
  items: StockItem[]
  itemCount: number
  totalValue: number
}

export interface StockItemPayload {
  name: string
  sku?: string | null
  unit?: string
  quantity: number
  unitCost: number
}

export const inventoryService = {
  summary: () => get<InventorySummary>('/inventory'),
  create: (payload: StockItemPayload) => post<StockItem>('/inventory', payload),
  move: (id: number, type: 'IN' | 'OUT', quantity: number, unitCost: number) =>
    post<StockItem>(`/inventory/${id}/movement`, { type, quantity, unitCost }),
  remove: (id: number) => del<void>(`/inventory/${id}`),
}
