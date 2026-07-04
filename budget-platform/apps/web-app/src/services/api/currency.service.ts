import { get, put, del } from './client'

export interface ExchangeRate {
  id: number
  fromCurrency: string
  toCurrency: string
  rate: number
  updatedAt: string
}

export interface ExchangeRatePayload {
  fromCurrency: string
  toCurrency: string
  rate: number
}

export interface CurrencyBalance {
  currency: string
  balance: number
  balanceInBase: number | null
  converted: boolean
}

export interface NetWorth {
  baseCurrency: string
  totalInBase: number
  byCurrency: CurrencyBalance[]
  missingRates: string[]
}

/** Common ISO-4217 codes offered in dropdowns. Users can still type any 3-letter code. */
export const CURRENCIES = [
  'USD', 'EUR', 'GBP', 'INR', 'JPY', 'AUD', 'CAD', 'CHF', 'CNY', 'SGD', 'AED', 'NZD', 'ZAR', 'BRL',
]

export const currencyService = {
  rates: () => get<ExchangeRate[]>('/exchange-rates'),
  upsertRate: (payload: ExchangeRatePayload) => put<ExchangeRate>('/exchange-rates', payload),
  deleteRate: (id: number) => del<void>(`/exchange-rates/${id}`),
  netWorth: () => get<NetWorth>('/currency/net-worth'),
}
