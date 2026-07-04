import { get, post } from './client'

export type AccountType = 'ASSET' | 'LIABILITY' | 'EQUITY' | 'INCOME' | 'EXPENSE'

export interface LedgerAccount {
  id: number
  code: string | null
  name: string
  accountType: AccountType
  groupName: string | null
  walletId: number | null
  categoryId: number | null
  system: boolean
}

export interface TrialBalanceRow {
  accountId: number
  name: string
  accountType: AccountType
  debit: number
  credit: number
}

export interface TrialBalance {
  asOf: string
  baseCurrency: string
  rows: TrialBalanceRow[]
  totalDebit: number
  totalCredit: number
  balanced: boolean
}

export interface BackfillResult {
  accountsEnsured: number
  transactionsPosted: number
  openingsPosted: number
}

export interface JournalLineInput {
  accountId: number
  debit?: number | null
  credit?: number | null
}

export interface JournalEntry {
  id: number
  entryDate: string
  narration: string | null
  sourceType: 'TRANSACTION' | 'MANUAL' | 'OPENING'
  lines: { accountId: number; accountName: string; debit: number; credit: number }[]
}

export interface StatementLine { name: string; amount: number }

export interface ProfitLoss {
  from: string
  to: string
  baseCurrency: string
  income: StatementLine[]
  totalIncome: number
  expenses: StatementLine[]
  totalExpense: number
  netProfit: number
}

export interface BalanceSheet {
  asOf: string
  baseCurrency: string
  assets: StatementLine[]
  totalAssets: number
  liabilities: StatementLine[]
  totalLiabilities: number
  equity: StatementLine[]
  totalEquity: number
  retainedEarnings: number
  totalLiabilitiesAndEquity: number
  balanced: boolean
}

export const ledgerService = {
  profitLoss: (from?: string, to?: string) => {
    const q = new URLSearchParams()
    if (from) q.set('from', from); if (to) q.set('to', to)
    return get<ProfitLoss>(`/ledger/profit-loss${q.toString() ? `?${q}` : ''}`)
  },
  balanceSheet: (asOf?: string) => get<BalanceSheet>(`/ledger/balance-sheet${asOf ? `?asOf=${asOf}` : ''}`),

  accounts: () => get<LedgerAccount[]>('/ledger/accounts'),
  trialBalance: (asOf?: string) => get<TrialBalance>(`/ledger/trial-balance${asOf ? `?asOf=${asOf}` : ''}`),
  backfill: () => post<BackfillResult>('/ledger/backfill'),
  createAccount: (name: string, accountType: AccountType, groupName?: string) =>
    post<LedgerAccount>('/ledger/accounts', { name, accountType, groupName }),

  journal: () => get<JournalEntry[]>('/journal'),
  createJournal: (entryDate: string, narration: string, lines: JournalLineInput[]) =>
    post<JournalEntry>('/journal', { entryDate, narration, lines }),
}
