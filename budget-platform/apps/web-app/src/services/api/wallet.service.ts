import { get, post, put, patch, del } from './client'

export type WalletType = 'CASH' | 'BANK' | 'CARD' | 'SAVINGS' | 'INVESTMENT' | 'OTHER'

export interface Wallet {
  id: number
  name: string
  type: WalletType
  currency: string
  balance: number
  color: string | null
  icon: string | null
  archived: boolean
  createdAt: string
  updatedAt: string
}

export interface WalletPayload {
  name: string
  type: WalletType
  currency: string
  balance?: number
  color?: string | null
  icon?: string | null
}

export const walletService = {
  list: () => get<Wallet[]>('/wallets'),

  get: (id: number) => get<Wallet>(`/wallets/${id}`),

  create: (payload: WalletPayload) => post<Wallet>('/wallets', payload),

  update: (id: number, payload: WalletPayload) => put<Wallet>(`/wallets/${id}`, payload),

  archive: (id: number) => patch<Wallet>(`/wallets/${id}/archive`),

  unarchive: (id: number) => patch<Wallet>(`/wallets/${id}/unarchive`),

  remove: (id: number) => del<void>(`/wallets/${id}`),
}
