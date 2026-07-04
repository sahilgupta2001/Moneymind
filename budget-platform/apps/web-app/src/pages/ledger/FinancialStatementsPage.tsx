import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { ledgerService, ProfitLoss, BalanceSheet, StatementLine } from '@/services/api/ledger.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

function Section({ title, rows, total, ccy, totalClass = 'text-primary-900' }: {
  title: string; rows: StatementLine[]; total: number; ccy: string; totalClass?: string
}) {
  return (
    <div>
      <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-primary-500">{title}</p>
      <ul className="space-y-1.5 text-sm">
        {rows.length === 0 ? (
          <li className="text-primary-400">None</li>
        ) : rows.map((r) => (
          <li key={r.name} className="flex justify-between">
            <span className="text-primary-600">{r.name}</span>
            <span className="tabular-nums text-primary-900">{money(r.amount)}</span>
          </li>
        ))}
        <li className={`flex justify-between border-t border-white/60 pt-1.5 font-semibold ${totalClass}`}>
          <span>Total {title}</span>
          <span className="tabular-nums">{ccy} {money(total)}</span>
        </li>
      </ul>
    </div>
  )
}

export function FinancialStatementsPage() {
  const [pl, setPl] = useState<ProfitLoss | null>(null)
  const [bs, setBs] = useState<BalanceSheet | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([ledgerService.profitLoss(), ledgerService.balanceSheet()])
      .then(([p, b]) => { if (active) { setPl(p); setBs(b); setError('') } })
      .catch(() => { if (active) setError('Failed to load financial statements. Try rebuilding the ledger first.') })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">Financial Statements</h1>
        <p className="mt-1 text-sm text-primary-500">Profit &amp; Loss and Balance Sheet, generated from the double-entry ledger.</p>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          {pl && (
            <Card className="animate-fade-up">
              <div className="mb-4 flex items-center gap-2">
                <h2 className="text-base font-semibold text-primary-800">Profit &amp; Loss</h2>
                <span className="rounded-full bg-gold-100 px-2 py-0.5 text-xs font-medium text-gold-700">CA</span>
              </div>
              <p className="mb-4 text-xs text-primary-400">{pl.from} → {pl.to}</p>
              <div className="space-y-5">
                <Section title="Income" rows={pl.income} total={pl.totalIncome} ccy={pl.baseCurrency} />
                <Section title="Expenses" rows={pl.expenses} total={pl.totalExpense} ccy={pl.baseCurrency} />
                <div className={`flex justify-between rounded-xl px-3 py-2.5 text-sm font-bold ${pl.netProfit >= 0 ? 'bg-positive-50 text-positive-700' : 'bg-negative-50 text-negative-700'}`}>
                  <span>Net {pl.netProfit >= 0 ? 'Profit' : 'Loss'}</span>
                  <span className="tabular-nums">{pl.baseCurrency} {money(Math.abs(pl.netProfit))}</span>
                </div>
              </div>
            </Card>
          )}

          {bs && (
            <Card className="animate-fade-up" style={{ animationDelay: '80ms' }}>
              <div className="mb-4 flex items-center gap-2">
                <h2 className="text-base font-semibold text-primary-800">Balance Sheet</h2>
                <span className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${bs.balanced ? 'bg-positive-500 text-white' : 'bg-negative-500 text-white'}`}>
                  {bs.balanced ? 'BALANCED' : 'OUT OF BALANCE'}
                </span>
              </div>
              <p className="mb-4 text-xs text-primary-400">as of {bs.asOf}</p>
              <div className="space-y-5">
                <Section title="Assets" rows={bs.assets} total={bs.totalAssets} ccy={bs.baseCurrency} totalClass="text-positive-700" />
                <Section title="Liabilities" rows={bs.liabilities} total={bs.totalLiabilities} ccy={bs.baseCurrency} />
                <Section
                  title="Equity"
                  rows={[...bs.equity, { name: 'Retained earnings', amount: bs.retainedEarnings }]}
                  total={bs.totalEquity + bs.retainedEarnings}
                  ccy={bs.baseCurrency}
                />
                <div className="flex justify-between rounded-xl bg-primary-50 px-3 py-2.5 text-sm font-bold text-primary-900">
                  <span>Liabilities + Equity</span>
                  <span className="tabular-nums">{bs.baseCurrency} {money(bs.totalLiabilitiesAndEquity)}</span>
                </div>
              </div>
            </Card>
          )}
        </div>
      )}
    </div>
  )
}
