import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { OnboardingChecklist, OnboardingStep } from '@/components/dashboard/OnboardingChecklist'
import { useAuth } from '@/context/AuthContext'
import { walletService, Wallet } from '@/services/api/wallet.service'
import { transactionService, Transaction } from '@/services/api/transaction.service'
import { categoryService, Category } from '@/services/api/category.service'
import { budgetService, Budget } from '@/services/api/budget.service'
import { goalService, Goal } from '@/services/api/goal.service'
import { currencyService, NetWorth } from '@/services/api/currency.service'
import { analyticsService, AnalyticsSummary } from '@/services/api/analytics.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

function barColor(pct: number): string {
  if (pct >= 100) return 'bg-negative-500'
  if (pct >= 80) return 'bg-warning-500'
  return 'bg-positive-500'
}

// Small stat icons (24x24 stroke). Color is applied by the parent chip.
const statIcon = {
  balance: (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-5 w-5">
      <path d="M3 7a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" /><path d="M16 12h.01" /><path d="M3 9h18" />
    </svg>
  ),
  income: (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-5 w-5">
      <path d="M12 19V5" /><path d="m5 12 7-7 7 7" />
    </svg>
  ),
  expense: (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-5 w-5">
      <path d="M12 5v14" /><path d="m19 12-7 7-7-7" />
    </svg>
  ),
  savings: (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-5 w-5">
      <path d="M12 2v4" /><path d="M12 18v4" /><circle cx="12" cy="12" r="6" /><path d="M14.5 10c0-1-1-1.5-2.5-1.5S9.5 9 9.5 10s1 1.3 2.5 1.6 2.5.6 2.5 1.6-1 1.5-2.5 1.5-2.5-.5-2.5-1.5" />
    </svg>
  ),
} as const

// First and last day of the current month as yyyy-MM-dd (local, no timezone shift).
function currentMonthRange(): { from: string; to: string } {
  const now = new Date()
  const y = now.getFullYear()
  const m = now.getMonth()
  const pad = (n: number) => String(n).padStart(2, '0')
  const last = new Date(y, m + 1, 0).getDate()
  return { from: `${y}-${pad(m + 1)}-01`, to: `${y}-${pad(m + 1)}-${pad(last)}` }
}

export function DashboardPage() {
  const { user } = useAuth()

  const [wallets, setWallets] = useState<Wallet[]>([])
  const [transactions, setTransactions] = useState<Transaction[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [budgets, setBudgets] = useState<Budget[]>([])
  const [goals, setGoals] = useState<Goal[]>([])
  const [netWorth, setNetWorth] = useState<NetWorth | null>(null)
  const [monthSummary, setMonthSummary] = useState<AnalyticsSummary | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  // Flips true one frame after data loads so progress bars animate from 0 to their value.
  const [animateIn, setAnimateIn] = useState(false)

  useEffect(() => {
    if (loading) {
      setAnimateIn(false)
      return
    }
    const id = requestAnimationFrame(() => setAnimateIn(true))
    return () => cancelAnimationFrame(id)
  }, [loading])

  useEffect(() => {
    const { from, to } = currentMonthRange()
    void (async () => {
      setLoading(true)
      setError(null)
      try {
        const [w, t, c, b, g, nw, sum] = await Promise.all([
          walletService.list(),
          transactionService.list({}, 0, 20),
          categoryService.list(),
          budgetService.list(),
          goalService.list(),
          currencyService.netWorth(),
          analyticsService.summary(from, to),
        ])
        setWallets(w)
        setTransactions(t.content)
        setCategories(c)
        setBudgets(b)
        setGoals(g)
        setNetWorth(nw)
        setMonthSummary(sum)
      } catch {
        setError('Failed to load your dashboard.')
      } finally {
        setLoading(false)
      }
    })()
  }, [])

  const totalBalance = useMemo(
    () => wallets.filter((w) => !w.archived).reduce((sum, w) => sum + w.balance, 0),
    [wallets],
  )

  const onboardingSteps: OnboardingStep[] = [
    { label: 'Create your first wallet', description: 'Add a bank account, cash, or card to track.', to: '/wallets', done: wallets.length > 0 },
    { label: 'Add a category', description: 'Organize your income and expenses.', to: '/categories', done: categories.length > 0 },
    { label: 'Record a transaction', description: 'Log some income or an expense.', to: '/transactions', done: transactions.length > 0 },
    { label: 'Set a budget or goal', description: 'Plan spending or save toward a target.', to: '/budgets', done: budgets.length > 0 || goals.length > 0 },
  ]

  // Monthly figures come from the analytics summary endpoint, which aggregates the
  // full month server-side (in the user's base currency) rather than the 20 most
  // recent transactions fetched for the list below.
  const monthlyIncome = monthSummary?.income ?? 0
  const monthlyExpenses = monthSummary?.expense ?? 0
  const savingsRate = monthlyIncome > 0 ? monthSummary?.savingsRate ?? null : null

  const recentTransactions = useMemo(
    () =>
      [...transactions]
        .sort((a, b) =>
          a.occurredOn === b.occurredOn
            ? b.createdAt.localeCompare(a.createdAt)
            : b.occurredOn.localeCompare(a.occurredOn),
        )
        .slice(0, 5),
    [transactions],
  )

  // Prefer the backend net worth (all currencies converted to base); fall back to a raw
  // client-side sum only until that figure loads.
  const totalBalanceValue = netWorth
    ? `${netWorth.baseCurrency} ${money(netWorth.totalInBase)}`
    : money(totalBalance)

  const statCards = [
    {
      title: 'Total Balance',
      value: totalBalanceValue,
      description: netWorth ? 'Net worth across wallets' : 'Across all wallets',
      icon: statIcon.balance,
      chip: 'bg-primary-100 text-primary-600',
      valueClass: 'text-primary-900',
    },
    {
      title: 'Monthly Income',
      value: money(monthlyIncome),
      description: 'This month',
      icon: statIcon.income,
      chip: 'bg-positive-50 text-positive-700',
      valueClass: 'text-primary-900',
    },
    {
      title: 'Monthly Expenses',
      value: money(monthlyExpenses),
      description: 'This month',
      icon: statIcon.expense,
      chip: 'bg-negative-50 text-negative-600',
      valueClass: 'text-primary-900',
    },
    {
      title: 'Savings Rate',
      value: savingsRate === null ? '—' : `${savingsRate.toFixed(0)}%`,
      description: 'This month',
      icon: statIcon.savings,
      chip: 'bg-gold-100 text-gold-700',
      valueClass: 'text-primary-900',
    },
  ]

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">
          Welcome back{user?.name ? `, ${user.name}` : ''}!
        </h1>
        <p className="mt-1 text-sm text-primary-500">Your financial overview at a glance.</p>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {!loading && <OnboardingChecklist steps={onboardingSteps} />}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {statCards.map((stat, i) => (
          <Card
            key={stat.title}
            className="group animate-fade-up transition-all duration-300 ease-spring hover:-translate-y-1 hover:shadow-glass-lg"
            style={{ animationDelay: `${i * 80}ms` }}
          >
            <div className="flex items-start justify-between">
              <p className="text-sm font-medium text-primary-500">{stat.title}</p>
              <span className={`flex h-9 w-9 items-center justify-center rounded-xl ${stat.chip} transition-transform duration-300 group-hover:scale-110`}>
                {stat.icon}
              </span>
            </div>
            <p className={`mt-3 text-3xl font-bold tabular-nums ${stat.valueClass}`}>
              {loading ? <span className="inline-block h-8 w-24 animate-pulse rounded-lg bg-primary-100/70 align-middle" /> : stat.value}
            </p>
            <p className="mt-1 text-xs text-primary-400">{stat.description}</p>
          </Card>
        ))}
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <Card className="animate-fade-up" style={{ animationDelay: '320ms' }}>
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold text-primary-800">Recent Transactions</h2>
            <Link to="/transactions" className="text-sm font-semibold text-primary-600 hover:text-gold-600">
              View all
            </Link>
          </div>
          {loading ? (
            <p className="text-sm text-primary-400">Loading…</p>
          ) : recentTransactions.length === 0 ? (
            <EmptyState
              compact
              title="No transactions yet"
              description="Record your income and expenses to see them here."
              action={{ label: 'Add a transaction', to: '/transactions' }}
            />
          ) : (
            <ul className="divide-y divide-gray-100">
              {recentTransactions.map((t, i) => {
                const sign = t.type === 'INCOME' ? '+' : t.type === 'EXPENSE' ? '−' : ''
                const amountColor =
                  t.type === 'INCOME'
                    ? 'text-positive-600'
                    : t.type === 'EXPENSE'
                      ? 'text-negative-600'
                      : 'text-primary-600'
                const label =
                  t.description ||
                  t.categoryName ||
                  (t.type === 'TRANSFER' ? 'Transfer' : t.type.charAt(0) + t.type.slice(1).toLowerCase())
                const sub =
                  t.type === 'TRANSFER'
                    ? `${t.walletName ?? '—'} → ${t.toWalletName ?? '—'}`
                    : (t.walletName ?? '—')
                return (
                  <li
                    key={t.id}
                    className="-mx-2 flex animate-fade-up items-center justify-between rounded-lg px-2 py-3 transition-colors duration-200 hover:bg-primary-50/60"
                    style={{ animationDelay: `${380 + i * 60}ms` }}
                  >
                    <div className="min-w-0">
                      <p className="truncate text-sm font-medium text-primary-900">{label}</p>
                      <p className="truncate text-xs text-primary-400">
                        {sub} · {t.occurredOn}
                      </p>
                    </div>
                    <span className={`ml-3 shrink-0 text-sm font-semibold tabular-nums ${amountColor}`}>
                      {sign}
                      {money(t.amount)}
                    </span>
                  </li>
                )
              })}
            </ul>
          )}
        </Card>

        <Card className="animate-fade-up" style={{ animationDelay: '400ms' }}>
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-base font-semibold text-primary-800">Budget Overview</h2>
            <Link to="/budgets" className="text-sm font-semibold text-primary-600 hover:text-gold-600">
              Manage
            </Link>
          </div>
          {loading ? (
            <p className="text-sm text-primary-400">Loading…</p>
          ) : budgets.length === 0 ? (
            <EmptyState
              compact
              title="No budgets yet"
              description="Set spending limits per category to track them here."
              action={{ label: 'Create a budget', to: '/budgets' }}
            />
          ) : (
            <ul className="space-y-4">
              {budgets.slice(0, 5).map((budget) => {
                const pct = budget.amount > 0 ? (budget.spent / budget.amount) * 100 : 0
                const over = budget.remaining < 0
                return (
                  <li key={budget.id}>
                    <div className="mb-1 flex justify-between text-sm">
                      <span className="font-medium text-primary-700">{budget.categoryName}</span>
                      <span className={`tabular-nums ${over ? 'font-semibold text-negative-600' : 'text-primary-500'}`}>
                        {money(budget.spent)} / {money(budget.amount)}
                      </span>
                    </div>
                    <div className="h-2 w-full overflow-hidden rounded-full bg-primary-100/60">
                      <div
                        className={`h-full rounded-full ${barColor(pct)} transition-[width] duration-700 ease-spring`}
                        style={{ width: animateIn ? `${Math.min(pct, 100)}%` : '0%' }}
                      />
                    </div>
                  </li>
                )
              })}
            </ul>
          )}
        </Card>
      </div>

      <Card className="animate-fade-up" style={{ animationDelay: '480ms' }}>
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-base font-semibold text-primary-800">Goals Overview</h2>
          <Link to="/goals" className="text-sm font-semibold text-primary-600 hover:text-gold-600">
            Manage
          </Link>
        </div>
        {loading ? (
          <p className="text-sm text-primary-400">Loading…</p>
        ) : goals.length === 0 ? (
          <EmptyState
            compact
            title="No goals yet"
            description="Set savings targets and track your progress here."
            action={{ label: 'Create a goal', to: '/goals' }}
          />
        ) : (
          <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {goals.slice(0, 4).map((goal, i) => {
              const pct = goal.targetAmount > 0 ? (goal.currentAmount / goal.targetAmount) * 100 : 0
              return (
                <li key={goal.id} className="animate-fade-up" style={{ animationDelay: `${520 + i * 70}ms` }}>
                  <div className="mb-1 flex justify-between text-sm">
                    <span className="font-medium text-primary-700 truncate pr-2">{goal.name}</span>
                    <span className={`shrink-0 tabular-nums ${goal.achieved ? 'font-semibold text-positive-600' : 'text-primary-500'}`}>
                      {goal.achieved ? '100%' : `${Math.min(pct, 100).toFixed(0)}%`}
                    </span>
                  </div>
                  <div className="h-2 w-full overflow-hidden rounded-full bg-primary-100/60">
                    <div
                      className={`h-full rounded-full ${goal.achieved ? 'bg-positive-500' : 'bg-gold-500'} transition-[width] duration-700 ease-spring`}
                      style={{ width: animateIn ? `${Math.min(pct, 100)}%` : '0%' }}
                    />
                  </div>
                  <p className="mt-1 text-xs text-primary-400 tabular-nums">
                    {money(goal.currentAmount)} of {money(goal.targetAmount)}
                  </p>
                </li>
              )
            })}
          </ul>
        )}
      </Card>
    </div>
  )
}
