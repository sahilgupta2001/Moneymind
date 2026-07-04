import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { useAuth } from '@/context/AuthContext'
import {
  currencyService,
  ExchangeRate,
  NetWorth,
  CURRENCIES,
} from '@/services/api/currency.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

const selectClass =
  'w-full rounded-xl border border-white/70 bg-white/70 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft backdrop-blur focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500'

export function ExchangeRatesPage() {
  const { user } = useAuth()
  const base = user?.baseCurrency ?? 'USD'

  const [rates, setRates] = useState<ExchangeRate[]>([])
  const [netWorth, setNetWorth] = useState<NetWorth | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [fromCurrency, setFromCurrency] = useState('EUR')
  const [toCurrency, setToCurrency] = useState(base)
  const [rate, setRate] = useState('')
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const load = async () => {
    setLoading(true)
    setError(null)
    try {
      const [r, nw] = await Promise.all([currencyService.rates(), currencyService.netWorth()])
      setRates(r)
      setNetWorth(nw)
    } catch {
      setError('Failed to load exchange rates.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault()
    const parsed = Number(rate)
    if (!Number.isFinite(parsed) || parsed <= 0) {
      setFormError('Enter a rate greater than zero.')
      return
    }
    if (fromCurrency === toCurrency) {
      setFormError('From and to currencies must differ.')
      return
    }
    setSaving(true)
    setFormError(null)
    try {
      await currencyService.upsertRate({ fromCurrency, toCurrency, rate: parsed })
      setRate('')
      await load()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to save rate.'
      setFormError(message)
    } finally {
      setSaving(false)
    }
  }

  const handleDelete = async (id: number) => {
    try {
      await currencyService.deleteRate(id)
      await load()
    } catch {
      setError('Failed to delete rate.')
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">Exchange Rates</h1>
        <p className="mt-1 text-sm text-primary-500">
          Maintain conversion rates so balances and reports can be shown in your base currency
          (<span className="font-medium">{base}</span>). Inverse rates are derived automatically.
        </p>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      <Card>
        <h2 className="mb-1 text-base font-semibold text-primary-700">Net Worth</h2>
        <p className="mb-4 text-xs text-primary-400">All wallet balances converted into {base}.</p>
        {loading ? (
          <p className="text-sm text-primary-400">Loading…</p>
        ) : netWorth ? (
          <>
            <p className="text-3xl font-bold text-primary-900">
              {netWorth.baseCurrency} {money(netWorth.totalInBase)}
            </p>
            {netWorth.byCurrency.length > 0 && (
              <ul className="mt-4 divide-y divide-gray-100">
                {netWorth.byCurrency.map((c) => (
                  <li key={c.currency} className="flex items-center justify-between py-2 text-sm">
                    <span className="font-medium text-primary-700">
                      {c.currency} {money(c.balance)}
                    </span>
                    <span className={c.converted ? 'text-primary-500' : 'text-warning-600'}>
                      {c.converted && c.balanceInBase !== null
                        ? `≈ ${base} ${money(c.balanceInBase)}`
                        : 'no rate — add one below'}
                    </span>
                  </li>
                ))}
              </ul>
            )}
            {netWorth.missingRates.length > 0 && (
              <p className="mt-3 text-xs text-warning-600">
                Missing rates for: {netWorth.missingRates.join(', ')} → {base}. These are excluded
                from the total above.
              </p>
            )}
          </>
        ) : null}
      </Card>

      <Card>
        <h2 className="mb-4 text-base font-semibold text-primary-700">Add / Update a Rate</h2>
        <form onSubmit={handleSave} className="grid grid-cols-1 gap-4 sm:grid-cols-4 sm:items-end">
          <div>
            <label htmlFor="from-ccy" className="mb-1 block text-sm font-medium text-primary-700">From</label>
            <select
              id="from-ccy"
              className={selectClass}
              value={fromCurrency}
              onChange={(e) => setFromCurrency(e.target.value)}
            >
              {CURRENCIES.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
          </div>
          <div>
            <label htmlFor="to-ccy" className="mb-1 block text-sm font-medium text-primary-700">To</label>
            <select
              id="to-ccy"
              className={selectClass}
              value={toCurrency}
              onChange={(e) => setToCurrency(e.target.value)}
            >
              {CURRENCIES.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
          </div>
          <Input
            id="rate"
            label="Rate"
            type="number"
            step="any"
            value={rate}
            onChange={(e) => setRate(e.target.value)}
            placeholder={`1 ${fromCurrency} = ? ${toCurrency}`}
            required
          />
          <Button type="submit" loading={saving}>Save Rate</Button>
        </form>
        {formError && <p className="mt-3 text-sm text-negative-600">{formError}</p>}
        <p className="mt-2 text-xs text-primary-400">
          Rate means: 1 {fromCurrency} = (rate) {toCurrency}.
        </p>
      </Card>

      <Card>
        <h2 className="mb-4 text-base font-semibold text-primary-700">Your Rates</h2>
        {loading ? (
          <p className="text-sm text-primary-400">Loading…</p>
        ) : rates.length === 0 ? (
          <p className="text-sm text-primary-400">No rates yet. Add one above.</p>
        ) : (
          <ul className="divide-y divide-gray-100">
            {rates.map((r) => (
              <li key={r.id} className="flex items-center justify-between py-3 text-sm">
                <span className="font-medium text-primary-700">
                  1 {r.fromCurrency} = {money(r.rate)} {r.toCurrency}
                </span>
                <button
                  type="button"
                  onClick={() => handleDelete(r.id)}
                  className="text-xs font-medium text-negative-600 hover:text-negative-700"
                >
                  Delete
                </button>
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  )
}
