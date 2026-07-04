import { useEffect, useMemo, useState } from 'react'
import { Card } from '@/components/ui/Card'
import {
  analyticsService,
  AnalyticsSummary,
  CategoryBreakdown,
  TrendPoint,
} from '@/services/api/analytics.service'

type Period = 'month' | 'quarter' | 'year'

const PERIODS: { key: Period; label: string }[] = [
  { key: 'month', label: 'This Month' },
  { key: 'quarter', label: 'Last 3 Months' },
  { key: 'year', label: 'This Year' },
]

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

function fmtDate(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function periodRange(p: Period): { from: string; to: string } {
  const now = new Date()
  const y = now.getFullYear()
  const m = now.getMonth()
  if (p === 'month') return { from: fmtDate(new Date(y, m, 1)), to: fmtDate(new Date(y, m + 1, 0)) }
  if (p === 'quarter') return { from: fmtDate(new Date(y, m - 2, 1)), to: fmtDate(new Date(y, m + 1, 0)) }
  return { from: fmtDate(new Date(y, 0, 1)), to: fmtDate(new Date(y, 11, 31)) }
}

// "2026-06" -> "Jun"
function monthLabel(ym: string): string {
  const [y, m] = ym.split('-').map(Number)
  return new Date(y, m - 1, 1).toLocaleString(undefined, { month: 'short' })
}

export function AnalyticsPage() {
  const [period, setPeriod] = useState<Period>('month')
  const [summary, setSummary] = useState<AnalyticsSummary | null>(null)
  const [categories, setCategories] = useState<CategoryBreakdown[]>([])
  const [trend, setTrend] = useState<TrendPoint[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  // Period-scoped data (summary + category breakdown).
  useEffect(() => {
    const { from, to } = periodRange(period)
    void (async () => {
      setLoading(true)
      setError(null)
      try {
        const [s, c] = await Promise.all([
          analyticsService.summary(from, to),
          analyticsService.byCategory('EXPENSE', from, to),
        ])
        setSummary(s)
        setCategories(c)
      } catch {
        setError('Failed to load analytics.')
      } finally {
        setLoading(false)
      }
    })()
  }, [period])

  // Trend is always the last 6 months, independent of the period selector.
  useEffect(() => {
    void (async () => {
      try {
        setTrend(await analyticsService.trend(6))
      } catch {
        /* trend failure is non-fatal; the section just stays empty */
      }
    })()
  }, [])

  const trendMax = useMemo(
    () => Math.max(1, ...trend.flatMap((p) => [p.income, p.expense])),
    [trend],
  )

  const stats = [
    { title: 'Income', value: summary ? money(summary.income) : '—', color: 'text-positive-700' },
    { title: 'Expenses', value: summary ? money(summary.expense) : '—', color: 'text-negative-600' },
    {
      title: 'Net',
      value: summary ? money(summary.net) : '—',
      color: summary && summary.net < 0 ? 'text-negative-600' : 'text-primary-900',
    },
    {
      title: 'Savings Rate',
      value: summary ? `${summary.savingsRate.toFixed(0)}%` : '—',
      color: 'text-gold-700',
    },
  ]

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Analytics</h1>
          <p className="mt-1 text-sm text-primary-500">Understand where your money comes from and goes.</p>
        </div>
        <div className="glass inline-flex rounded-xl p-1">
          {PERIODS.map((p) => (
            <button
              key={p.key}
              onClick={() => setPeriod(p.key)}
              className={`cursor-pointer rounded-lg px-3 py-1.5 text-sm font-medium transition-all duration-200 ${
                period === p.key
                  ? 'bg-primary-600 text-white shadow-soft'
                  : 'text-primary-500 hover:text-primary-800'
              }`}
            >
              {p.label}
            </button>
          ))}
        </div>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {stats.map((s) => (
          <Card key={s.title}>
            <p className="text-sm font-medium text-primary-500">{s.title}</p>
            <p className={`mt-2 text-2xl font-bold tabular-nums ${s.color}`}>{loading ? '…' : s.value}</p>
          </Card>
        ))}
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <Card>
          <h2 className="mb-4 text-base font-semibold text-primary-800">Spending by Category</h2>
          {loading ? (
            <p className="text-sm text-primary-400">Loading…</p>
          ) : categories.length === 0 ? (
            <p className="text-sm text-primary-400">No expenses in this period.</p>
          ) : (
            <ul className="space-y-3">
              {categories.map((c) => (
                <li key={c.categoryId ?? 'uncategorized'}>
                  <div className="mb-1 flex justify-between text-sm">
                    <span className="font-medium text-primary-700">{c.categoryName}</span>
                    <span className="tabular-nums text-primary-500">
                      {money(c.total)} · {c.percentage.toFixed(0)}%
                    </span>
                  </div>
                  <div className="h-2.5 w-full overflow-hidden rounded-full bg-primary-100/60">
                    <div
                      className="h-full rounded-full bg-gradient-to-r from-primary-600 to-primary-400"
                      style={{ width: `${Math.min(c.percentage, 100)}%` }}
                    />
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card>
          <h2 className="mb-1 text-base font-semibold text-primary-800">Income vs Expenses</h2>
          <p className="mb-4 text-xs text-primary-400">Last 6 months</p>
          {trend.length === 0 ? (
            <p className="text-sm text-primary-400">Not enough data yet.</p>
          ) : (
            <>
              {/* Plot area with subtle horizontal gridlines for readability */}
              <div className="relative h-44">
                <div className="pointer-events-none absolute inset-0 flex flex-col justify-between">
                  {[0, 1, 2, 3].map((i) => (
                    <div key={i} className="border-t border-primary-100/70" />
                  ))}
                </div>
                <div className="relative flex h-full items-end justify-between gap-3">
                  {trend.map((p) => (
                    <div key={p.month} className="flex flex-1 flex-col items-center gap-1.5">
                      <div className="flex h-[calc(100%-1.5rem)] w-full items-end justify-center gap-1.5">
                        <div
                          className="w-1/2 rounded-t-md bg-gradient-to-t from-positive-600 to-positive-500 transition-all duration-300 hover:opacity-80"
                          style={{ height: `${Math.max((p.income / trendMax) * 100, 1)}%` }}
                          title={`Income ${money(p.income)}`}
                        />
                        <div
                          className="w-1/2 rounded-t-md bg-gradient-to-t from-negative-600 to-negative-500 transition-all duration-300 hover:opacity-80"
                          style={{ height: `${Math.max((p.expense / trendMax) * 100, 1)}%` }}
                          title={`Expense ${money(p.expense)}`}
                        />
                      </div>
                      <span className="text-xs font-medium text-primary-500">{monthLabel(p.month)}</span>
                    </div>
                  ))}
                </div>
              </div>
              <div className="mt-4 flex items-center justify-center gap-5 text-xs font-medium text-primary-500">
                <span className="flex items-center gap-1.5">
                  <span className="h-2.5 w-2.5 rounded-full bg-positive-500" /> Income
                </span>
                <span className="flex items-center gap-1.5">
                  <span className="h-2.5 w-2.5 rounded-full bg-negative-500" /> Expenses
                </span>
              </div>
            </>
          )}
        </Card>
      </div>
    </div>
  )
}
