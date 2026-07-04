import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { reportService, Statement, TaxSummary, TaxEstimate } from '@/services/api/report.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

function fmt(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function presetRange(key: 'month' | 'lastMonth' | 'year'): { from: string; to: string } {
  const now = new Date()
  const y = now.getFullYear()
  const m = now.getMonth()
  if (key === 'month') return { from: fmt(new Date(y, m, 1)), to: fmt(new Date(y, m + 1, 0)) }
  if (key === 'lastMonth') return { from: fmt(new Date(y, m - 1, 1)), to: fmt(new Date(y, m, 0)) }
  return { from: fmt(new Date(y, 0, 1)), to: fmt(new Date(y, 11, 31)) }
}

const PRESETS: { key: 'month' | 'lastMonth' | 'year'; label: string }[] = [
  { key: 'month', label: 'This Month' },
  { key: 'lastMonth', label: 'Last Month' },
  { key: 'year', label: 'This Year' },
]

const inputClass =
  'rounded-lg border border-white/70 px-3 py-1.5 text-sm text-primary-900 shadow-sm focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500'

export function ReportsPage() {
  const [range, setRange] = useState(() => presetRange('month'))
  const [statement, setStatement] = useState<Statement | null>(null)
  const [taxSummary, setTaxSummary] = useState<TaxSummary | null>(null)
  const [taxEstimate, setTaxEstimate] = useState<TaxEstimate | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [downloading, setDownloading] = useState(false)
  const [downloadingTally, setDownloadingTally] = useState(false)

  useEffect(() => {
    void (async () => {
      setLoading(true)
      setError(null)
      try {
        const [stmt, tax, est] = await Promise.all([
          reportService.statement(range.from, range.to),
          reportService.taxSummary(range.from, range.to),
          reportService.taxEstimate(range.from, range.to),
        ])
        setStatement(stmt)
        setTaxSummary(tax)
        setTaxEstimate(est)
      } catch {
        setError('Failed to load the report.')
      } finally {
        setLoading(false)
      }
    })()
  }, [range.from, range.to])

  const handleDownload = async () => {
    setDownloading(true)
    try {
      await reportService.downloadCsv(range.from, range.to)
    } catch {
      setError('Failed to download CSV.')
    } finally {
      setDownloading(false)
    }
  }

  const handleDownloadTally = async () => {
    setDownloadingTally(true)
    try {
      await reportService.downloadTally(range.from, range.to)
    } catch {
      setError('Failed to download Tally XML.')
    } finally {
      setDownloadingTally(false)
    }
  }

  return (
    <div className="space-y-6">
      <div className="no-print flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Reports</h1>
          <p className="mt-1 text-sm text-primary-500">Generate a statement, then export to CSV or PDF.</p>
        </div>
        <div className="flex gap-2">
          <Button variant="secondary" onClick={handleDownload} loading={downloading}>
            Download CSV
          </Button>
          <Button variant="secondary" onClick={handleDownloadTally} loading={downloadingTally}>
            Export to Tally
          </Button>
          <Button onClick={() => window.print()} disabled={!statement}>
            Print / Save PDF
          </Button>
        </div>
      </div>

      <Card className="no-print">
        <div className="flex flex-wrap items-center gap-3">
          <div className="flex gap-1">
            {PRESETS.map((p) => {
              const r = presetRange(p.key)
              const active = r.from === range.from && r.to === range.to
              return (
                <button
                  key={p.key}
                  onClick={() => setRange(r)}
                  className={`rounded-md px-3 py-1.5 text-sm font-medium transition-colors ${
                    active ? 'bg-primary-600 text-white' : 'bg-primary-100/60 text-primary-500 hover:text-primary-900'
                  }`}
                >
                  {p.label}
                </button>
              )
            })}
          </div>
          <div className="flex items-center gap-2 text-sm text-primary-500">
            <label className="flex items-center gap-1">
              From
              <input
                type="date"
                className={inputClass}
                value={range.from}
                onChange={(e) => setRange((r) => ({ ...r, from: e.target.value }))}
              />
            </label>
            <label className="flex items-center gap-1">
              To
              <input
                type="date"
                className={inputClass}
                value={range.to}
                onChange={(e) => setRange((r) => ({ ...r, to: e.target.value }))}
              />
            </label>
          </div>
        </div>
      </Card>

      {error && (
        <Card className="no-print border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {loading ? (
        <p className="text-sm text-primary-400">Loading report…</p>
      ) : statement ? (
        <div id="report-printable" className="space-y-6">
          <Card>
            <div className="flex items-start justify-between">
              <div>
                <h2 className="text-lg font-semibold text-primary-900">Financial Statement</h2>
                <p className="text-sm text-primary-500">
                  {statement.from} → {statement.to} · {statement.transactionCount} transactions
                </p>
              </div>
              <span className="text-sm font-bold text-primary-700">MoneyMind</span>
            </div>

            <div className="mt-4 grid grid-cols-3 gap-4">
              <div>
                <p className="text-xs font-medium text-primary-500">Income</p>
                <p className="text-xl font-bold text-positive-600">{money(statement.totalIncome)}</p>
              </div>
              <div>
                <p className="text-xs font-medium text-primary-500">Expenses</p>
                <p className="text-xl font-bold text-negative-600">{money(statement.totalExpense)}</p>
              </div>
              <div>
                <p className="text-xs font-medium text-primary-500">Net</p>
                <p className={`text-xl font-bold ${statement.net < 0 ? 'text-negative-600' : 'text-primary-900'}`}>
                  {money(statement.net)}
                </p>
              </div>
            </div>
          </Card>

          {taxSummary && <TaxSummaryCard tax={taxSummary} />}

          {taxEstimate && <TaxEstimateCard est={taxEstimate} />}

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
            <BreakdownCard title="Income by Category" rows={statement.incomeByCategory} empty="No income." />
            <BreakdownCard title="Expenses by Category" rows={statement.expenseByCategory} empty="No expenses." />
          </div>

          <Card>
            <h3 className="mb-3 text-base font-semibold text-primary-700">Wallet Activity</h3>
            {statement.byWallet.length === 0 ? (
              <p className="text-sm text-primary-400">No activity.</p>
            ) : (
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-white/60 text-left text-xs uppercase text-primary-400">
                    <th className="py-2">Wallet</th>
                    <th className="py-2 text-right">In</th>
                    <th className="py-2 text-right">Out</th>
                    <th className="py-2 text-right">Net</th>
                  </tr>
                </thead>
                <tbody>
                  {statement.byWallet.map((w) => (
                    <tr key={w.walletName} className="border-b border-white/40">
                      <td className="py-2 font-medium text-primary-700">{w.walletName}</td>
                      <td className="py-2 text-right text-positive-600">{money(w.inflow)}</td>
                      <td className="py-2 text-right text-negative-600">{money(w.outflow)}</td>
                      <td className={`py-2 text-right ${w.net < 0 ? 'text-negative-600' : 'text-primary-900'}`}>
                        {money(w.net)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </Card>

          <Card>
            <h3 className="mb-3 text-base font-semibold text-primary-700">Transactions</h3>
            {statement.transactions.length === 0 ? (
              <p className="text-sm text-primary-400">No transactions in this period.</p>
            ) : (
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-white/60 text-left text-xs uppercase text-primary-400">
                    <th className="py-2">Date</th>
                    <th className="py-2">Type</th>
                    <th className="py-2">Category</th>
                    <th className="py-2">Wallet</th>
                    <th className="py-2 text-right">Amount</th>
                  </tr>
                </thead>
                <tbody>
                  {statement.transactions.map((t) => (
                    <tr key={t.id} className="border-b border-white/40">
                      <td className="py-2 text-primary-500">{t.occurredOn}</td>
                      <td className="py-2">{t.type.charAt(0) + t.type.slice(1).toLowerCase()}</td>
                      <td className="py-2 text-primary-700">
                        {t.type === 'TRANSFER'
                          ? `${t.walletName ?? '—'} → ${t.toWalletName ?? '—'}`
                          : (t.categoryName ?? '—')}
                      </td>
                      <td className="py-2 text-primary-700">{t.walletName ?? '—'}</td>
                      <td
                        className={`py-2 text-right font-medium ${
                          t.type === 'INCOME'
                            ? 'text-positive-600'
                            : t.type === 'EXPENSE'
                              ? 'text-negative-600'
                              : 'text-primary-500'
                        }`}
                      >
                        {money(t.amount)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </Card>
        </div>
      ) : null}
    </div>
  )
}

function BreakdownCard({
  title,
  rows,
  empty,
}: {
  title: string
  rows: { categoryName: string; total: number }[]
  empty: string
}) {
  const total = rows.reduce((sum, r) => sum + r.total, 0)
  return (
    <Card>
      <h3 className="mb-3 text-base font-semibold text-primary-700">{title}</h3>
      {rows.length === 0 ? (
        <p className="text-sm text-primary-400">{empty}</p>
      ) : (
        <ul className="space-y-2 text-sm">
          {rows.map((r) => (
            <li key={r.categoryName} className="flex justify-between">
              <span className="text-primary-500">{r.categoryName}</span>
              <span className="font-medium text-primary-900">{money(r.total)}</span>
            </li>
          ))}
          <li className="flex justify-between border-t border-white/60 pt-2 font-semibold text-primary-900">
            <span>Total</span>
            <span>{money(total)}</span>
          </li>
        </ul>
      )}
    </Card>
  )
}

function TaxSummaryCard({ tax }: { tax: TaxSummary }) {
  const ccy = tax.baseCurrency
  const fmt = (n: number) => `${ccy} ${money(n)}`
  return (
    <Card>
      <div className="mb-4 flex items-center gap-2">
        <h3 className="text-base font-semibold text-primary-800">Tax Summary</h3>
        <span className="rounded-full bg-gold-100 px-2 py-0.5 text-xs font-medium text-gold-700">CA</span>
      </div>

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        {/* Income-tax deductions */}
        <div>
          <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-primary-500">
            Deductions claimed (Income Tax)
          </p>
          {tax.deductions.length === 0 ? (
            <p className="text-sm text-primary-400">No deduction-tagged transactions in this period.</p>
          ) : (
            <ul className="space-y-2 text-sm">
              {tax.deductions.map((d) => (
                <li key={d.section} className="flex justify-between">
                  <span className="text-primary-500">Section {d.section}</span>
                  <span className="font-medium text-primary-900 tabular-nums">{fmt(d.total)}</span>
                </li>
              ))}
              <li className="flex justify-between border-t border-white/60 pt-2 font-semibold text-primary-900">
                <span>Total deductions</span>
                <span className="tabular-nums">{fmt(tax.totalDeductions)}</span>
              </li>
            </ul>
          )}
        </div>

        {/* GST position */}
        <div>
          <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-primary-500">GST position</p>
          <ul className="space-y-2 text-sm">
            <li className="flex justify-between">
              <span className="text-primary-500">Output GST (on income)</span>
              <span className="font-medium text-primary-900 tabular-nums">{fmt(tax.gstOutput)}</span>
            </li>
            <li className="flex justify-between">
              <span className="text-primary-500">Input GST (on expenses)</span>
              <span className="font-medium text-primary-900 tabular-nums">{fmt(tax.gstInput)}</span>
            </li>
            <li className="flex justify-between border-t border-white/60 pt-2 font-semibold">
              <span className="text-primary-700">Net GST {tax.netGst >= 0 ? 'payable' : 'credit'}</span>
              <span className={`tabular-nums ${tax.netGst >= 0 ? 'text-negative-600' : 'text-positive-600'}`}>
                {fmt(Math.abs(tax.netGst))}
              </span>
            </li>
          </ul>
          <p className="mt-3 mb-2 text-xs font-semibold uppercase tracking-wide text-primary-500">Business (vs personal)</p>
          <ul className="space-y-2 text-sm">
            <li className="flex justify-between">
              <span className="text-primary-500">Business income</span>
              <span className="font-medium text-positive-600 tabular-nums">{fmt(tax.businessIncome)}</span>
            </li>
            <li className="flex justify-between">
              <span className="text-primary-500">Business expense</span>
              <span className="font-medium text-negative-600 tabular-nums">{fmt(tax.businessExpense)}</span>
            </li>
            <li className="flex justify-between border-t border-white/60 pt-2 font-semibold text-primary-900">
              <span>Net business</span>
              <span className="tabular-nums">{fmt(tax.businessNet)}</span>
            </li>
          </ul>
          <p className="mt-3 mb-2 text-xs font-semibold uppercase tracking-wide text-primary-500">TDS</p>
          <ul className="space-y-2 text-sm">
            <li className="flex justify-between">
              <span className="text-primary-500">TDS credit (on income, 26AS)</span>
              <span className="font-medium text-positive-600 tabular-nums">{fmt(tax.tdsCredit)}</span>
            </li>
            <li className="flex justify-between">
              <span className="text-primary-500">TDS deducted (to deposit)</span>
              <span className="font-medium text-primary-900 tabular-nums">{fmt(tax.tdsDeducted)}</span>
            </li>
          </ul>
        </div>
      </div>
      <p className="mt-4 text-xs text-primary-400">
        GST is derived treating tagged amounts as GST-inclusive. For estimation/hand-off to your CA — not tax advice.
      </p>
    </Card>
  )
}

function TaxEstimateCard({ est }: { est: TaxEstimate }) {
  const ccy = est.baseCurrency
  const fmt = (n: number) => `${ccy} ${money(n)}`
  const oldRec = est.recommendedRegime === 'OLD'

  const RegimeBox = ({ title, taxable, tax, recommended }: { title: string; taxable: number; tax: number; recommended: boolean }) => (
    <div className={`rounded-xl border p-4 ${recommended ? 'border-positive-500/50 bg-positive-50/50' : 'border-white/60 bg-white/50'}`}>
      <div className="mb-2 flex items-center justify-between">
        <p className="text-sm font-semibold text-primary-800">{title}</p>
        {recommended && (
          <span className="rounded-full bg-positive-500 px-2 py-0.5 text-[10px] font-bold text-white">RECOMMENDED</span>
        )}
      </div>
      <div className="flex justify-between text-sm">
        <span className="text-primary-500">Taxable income</span>
        <span className="font-medium text-primary-900 tabular-nums">{fmt(taxable)}</span>
      </div>
      <div className="mt-1 flex items-baseline justify-between">
        <span className="text-sm text-primary-500">Estimated tax</span>
        <span className="text-xl font-bold text-primary-900 tabular-nums">{fmt(tax)}</span>
      </div>
    </div>
  )

  return (
    <Card>
      <div className="mb-1 flex items-center gap-2">
        <h3 className="text-base font-semibold text-primary-800">Income Tax Estimate</h3>
        <span className="rounded-full bg-gold-100 px-2 py-0.5 text-xs font-medium text-gold-700">CA</span>
      </div>
      <p className="mb-4 text-sm text-primary-500">
        Gross income {fmt(est.grossIncome)} · deductions allowed {fmt(est.totalDeductions)} (FY 2024-25 slabs)
      </p>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <RegimeBox title="Old regime" taxable={est.taxableOldRegime} tax={est.taxOldRegime} recommended={oldRec} />
        <RegimeBox title="New regime" taxable={est.taxableNewRegime} tax={est.taxNewRegime} recommended={!oldRec} />
      </div>

      {est.estimatedSaving > 0 && (
        <p className="mt-4 rounded-lg bg-primary-50 px-3 py-2 text-sm text-primary-700">
          The <span className="font-semibold">{oldRec ? 'old' : 'new'}</span> regime saves you about{' '}
          <span className="font-semibold tabular-nums">{fmt(est.estimatedSaving)}</span> on these figures.
        </p>
      )}

      {est.deductionsApplied.length > 0 && (
        <div className="mt-4">
          <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-primary-500">Deductions applied (old regime, capped)</p>
          <ul className="space-y-1 text-sm">
            {est.deductionsApplied.map((d) => (
              <li key={d.section} className="flex justify-between">
                <span className="text-primary-500">
                  Section {d.section}
                  {d.allowed < d.claimed && (
                    <span className="ml-1 text-xs text-warning-600">(capped from {money(d.claimed)})</span>
                  )}
                </span>
                <span className="font-medium text-primary-900 tabular-nums">{fmt(d.allowed)}</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      <p className="mt-4 text-xs text-primary-400">
        Simplified estimate incl. 87A rebate &amp; 4% cess on the selected period's income. Not tax advice.
      </p>
    </Card>
  )
}
