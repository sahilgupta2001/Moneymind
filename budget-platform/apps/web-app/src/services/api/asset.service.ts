import { get, post, del } from './client'

export interface FixedAsset {
  id: number
  name: string
  cost: number
  purchaseDate: string
  usefulLifeYears: number
  salvageValue: number
  annualDepreciation: number
  accumulatedDepreciation: number
  bookValue: number
}

export interface FixedAssetPayload {
  name: string
  cost: number
  purchaseDate: string
  usefulLifeYears: number
  salvageValue?: number
}

export const assetService = {
  list: () => get<FixedAsset[]>('/assets'),
  create: (payload: FixedAssetPayload) => post<FixedAsset>('/assets', payload),
  remove: (id: number) => del<void>(`/assets/${id}`),
}
