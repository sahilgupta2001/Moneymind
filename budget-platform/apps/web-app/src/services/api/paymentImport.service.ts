import { get, post, del } from './client'

export type PaymentDirection = 'DEBIT' | 'CREDIT'
export type ImportSource = 'PASTE' | 'WEBHOOK'

export interface PendingImport {
  id: number
  rawText: string
  amount: number | null
  currency: string | null
  direction: PaymentDirection
  merchant: string | null
  occurredOn: string | null
  suggestedWalletId: number | null
  suggestedCategoryId: number | null
  confidence: number
  source: ImportSource
  createdAt: string
}

export interface ApiKeyResponse {
  apiKey: string
  ingestPath: string
}

export const paymentImportService = {
  // Parse a pasted message and stage it for review; returns the staged item (with guesses).
  parse: (rawText: string) =>
    post<PendingImport>('/imports/parse', { rawText }),

  listPending: () => get<PendingImport[]>('/imports'),

  pendingCount: () => get<{ count: number }>('/imports/pending-count'),

  confirm: (id: number, walletId: number, categoryId: number | null) =>
    post<void>(`/imports/${id}/confirm`, { walletId, categoryId }),

  reject: (id: number) => del<void>(`/imports/${id}`),

  generateApiKey: () => post<ApiKeyResponse>('/imports/api-key'),
}
