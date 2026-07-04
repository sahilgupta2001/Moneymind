import { apiClient, get } from './client'
import { Transaction } from './transaction.service'

export interface CategoryAmount {
  categoryName: string
  total: number
}

export interface WalletActivity {
  walletName: string
  inflow: number
  outflow: number
  net: number
}

export interface Statement {
  from: string
  to: string
  totalIncome: number
  totalExpense: number
  net: number
  transactionCount: number
  incomeByCategory: CategoryAmount[]
  expenseByCategory: CategoryAmount[]
  byWallet: WalletActivity[]
  transactions: Transaction[]
}

function rangeQuery(from?: string, to?: string): string {
  const params = new URLSearchParams()
  if (from) params.set('from', from)
  if (to) params.set('to', to)
  const qs = params.toString()
  return qs ? `?${qs}` : ''
}

export interface DeductionAmount {
  section: string
  total: number
}

export interface TaxSummary {
  from: string
  to: string
  baseCurrency: string
  deductions: DeductionAmount[]
  totalDeductions: number
  gstInput: number
  gstOutput: number
  netGst: number
  businessIncome: number
  businessExpense: number
  businessNet: number
  tdsCredit: number
  tdsDeducted: number
}

export interface DeductionApplied {
  section: string
  claimed: number
  allowed: number
}

export interface TaxEstimate {
  from: string
  to: string
  baseCurrency: string
  grossIncome: number
  deductionsApplied: DeductionApplied[]
  totalDeductions: number
  taxableOldRegime: number
  taxOldRegime: number
  taxableNewRegime: number
  taxNewRegime: number
  recommendedRegime: 'OLD' | 'NEW'
  recommendedTax: number
  estimatedSaving: number
}

export const reportService = {
  statement: (from?: string, to?: string) =>
    get<Statement>(`/reports/statement${rangeQuery(from, to)}`),

  taxSummary: (from?: string, to?: string) =>
    get<TaxSummary>(`/reports/tax-summary${rangeQuery(from, to)}`),

  taxEstimate: (from?: string, to?: string) =>
    get<TaxEstimate>(`/reports/tax-estimate${rangeQuery(from, to)}`),

  // Fetches the CSV as a blob (so the JWT header is sent) and triggers a browser download.
  downloadCsv: async (from?: string, to?: string) => {
    const res = await apiClient.get(`/reports/transactions.csv${rangeQuery(from, to)}`, {
      responseType: 'blob',
    })
    triggerDownload(res.data, 'text/csv', `transactions_${from ?? 'all'}_${to ?? 'all'}.csv`)
  },

  // Tally-importable XML of vouchers for the period.
  downloadTally: async (from?: string, to?: string) => {
    const res = await apiClient.get(`/reports/tally.xml${rangeQuery(from, to)}`, {
      responseType: 'blob',
    })
    triggerDownload(res.data, 'application/xml', `tally_${from ?? 'all'}_${to ?? 'all'}.xml`)
  },
}

function triggerDownload(data: BlobPart, mime: string, filename: string) {
  const url = URL.createObjectURL(new Blob([data], { type: mime }))
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
}
