import { get, patch } from './client'
import { TransactionType } from './transaction.service'

export interface ReconLine {
  transactionId: number
  occurredOn: string
  description: string
  type: TransactionType
  effect: number
  reconciled: boolean
}

export interface Reconciliation {
  walletId: number
  walletName: string
  currency: string
  bookBalance: number
  clearedBalance: number
  unreconciledCount: number
  lines: ReconLine[]
}

export const reconciliationService = {
  forWallet: (walletId: number) => get<Reconciliation>(`/reconciliation/${walletId}`),
  setReconciled: (transactionId: number, reconciled: boolean) =>
    patch<unknown>(`/transactions/${transactionId}/reconcile?reconciled=${reconciled}`),
}
