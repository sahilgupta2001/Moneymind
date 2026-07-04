import { useEffect, useMemo, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { budgetService, Budget, BudgetPeriod, BudgetPayload } from '@/services/api/budget.service'
import { categoryService, Category } from '@/services/api/category.service'

const PERIODS: BudgetPeriod[] = ['WEEKLY', 'MONTHLY', 'YEARLY']

const selectClass =
  'rounded-xl border border-white/70 bg-white/70 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft backdrop-blur focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500'

const emptyForm = (): BudgetPayload => ({ categoryId: 0, amount: 0, period: 'MONTHLY' })

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

function barColor(pct: number): string {
  if (pct >= 100) return 'bg-negative-500'
  if (pct >= 80) return 'bg-warning-500'
  return 'bg-primary-500'
}

export function BudgetsPage() {
  const [budgets, setBudgets] = useState<Budget[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [form, setForm] = useState<BudgetPayload>(emptyForm)
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const load = async () => {
    setError(null)
    try {
      const [b, c] = await Promise.all([budgetService.list(), categoryService.list()])
      setBudgets(b)
      setCategories(c)
    } catch {
      setError('Failed to load budgets.')
    }
  }

  useEffect(() => {
    void (async () => {
      setLoading(true)
      await load()
      setLoading(false)
    })()
  }, [])

  const expenseCategories = useMemo(
    () => categories.filter((c) => c.type === 'EXPENSE' && !c.archived),
    [categories],
  )

  // Categories available to budget: expense categories without a budget yet (plus the one being edited).
  const availableCategories = useMemo(() => {
    const budgetedIds = new Set(budgets.map((b) => b.categoryId))
    return expenseCategories.filter((c) => !budgetedIds.has(c.id) || c.id === form.categoryId)
  }, [expenseCategories, budgets, form.categoryId])

  const openCreate = () => {
    setEditingId(null)
    setForm({ ...emptyForm(), categoryId: 0 })
    setFormError(null)
    setShowForm(true)
  }

  const openEdit = (budget: Budget) => {
    setEditingId(budget.id)
    setForm({ categoryId: budget.categoryId, amount: budget.amount, period: budget.period })
    setFormError(null)
    setShowForm(true)
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!form.categoryId) {
      setFormError('Please select a category.')
      return
    }
    setSaving(true)
    setFormError(null)
    try {
      const payload: BudgetPayload = { ...form, categoryId: Number(form.categoryId), amount: Number(form.amount) }
      if (editingId !== null) {
        await budgetService.update(editingId, payload)
      } else {
        await budgetService.create(payload)
      }
      setShowForm(false)
      await load()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to save budget.'
      setFormError(message)
    } finally {
      setSaving(false)
    }
  }

  const handleDelete = async (budget: Budget) => {
    if (!window.confirm(`Delete the budget for "${budget.categoryName}"?`)) return
    try {
      await budgetService.remove(budget.id)
      await load()
    } catch {
      setError('Failed to delete budget.')
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Budgets</h1>
          <p className="mt-1 text-sm text-primary-500">Set spending limits per category and track usage.</p>
        </div>
        <Button onClick={openCreate} disabled={expenseCategories.length === 0}>
          New Budget
        </Button>
      </div>

      {expenseCategories.length === 0 && !loading && (
        <Card className="border-warning-500/30 bg-warning-50/80">
          <p className="text-sm text-warning-600">
            Create an expense category first — budgets are set on expense categories.
          </p>
        </Card>
      )}

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {loading ? (
        <p className="text-sm text-primary-400">Loading budgets…</p>
      ) : budgets.length === 0 ? (
        <Card>
          <p className="text-sm text-primary-400">No budgets yet. Create one to start tracking spending.</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {budgets.map((budget) => {
            const pct = budget.amount > 0 ? (budget.spent / budget.amount) * 100 : 0
            const over = budget.remaining < 0
            return (
              <Card key={budget.id}>
                <div className="flex items-start justify-between">
                  <div>
                    <h2 className="text-base font-semibold text-primary-900">{budget.categoryName}</h2>
                    <p className="text-xs text-primary-400">
                      {budget.period.charAt(0) + budget.period.slice(1).toLowerCase()} · {budget.periodStart} →{' '}
                      {budget.periodEnd}
                    </p>
                  </div>
                  <div className="flex gap-1">
                    <Button variant="ghost" size="sm" onClick={() => openEdit(budget)}>
                      Edit
                    </Button>
                    <Button variant="ghost" size="sm" className="!text-negative-600 hover:!bg-negative-50" onClick={() => handleDelete(budget)}>
                      Delete
                    </Button>
                  </div>
                </div>

                <div className="mt-4">
                  <div className="mb-1 flex justify-between text-sm">
                    <span className="text-primary-500">
                      {money(budget.spent)} of {money(budget.amount)}
                    </span>
                    <span className={over ? 'font-medium text-negative-600' : 'text-primary-500'}>
                      {over ? `${money(Math.abs(budget.remaining))} over` : `${money(budget.remaining)} left`}
                    </span>
                  </div>
                  <div className="h-2 w-full overflow-hidden rounded-full bg-primary-100/60">
                    <div
                      className={`h-full rounded-full ${barColor(pct)}`}
                      style={{ width: `${Math.min(pct, 100)}%` }}
                    />
                  </div>
                </div>
              </Card>
            )
          })}
        </div>
      )}

      {showForm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-900/40 backdrop-blur-sm p-4">
          <Card className="w-full max-w-md">
            <h2 className="mb-4 text-lg font-semibold text-primary-900">
              {editingId !== null ? 'Edit Budget' : 'New Budget'}
            </h2>
            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="flex flex-col gap-1">
                <label htmlFor="budget-category" className="text-sm font-medium text-primary-700">
                  Category
                </label>
                <select
                  id="budget-category"
                  className={selectClass}
                  value={form.categoryId || ''}
                  onChange={(e) => setForm({ ...form, categoryId: Number(e.target.value) })}
                  disabled={editingId !== null}
                  required
                >
                  <option value="" disabled>
                    Select a category
                  </option>
                  {availableCategories.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.parentId ? '— ' : ''}
                      {c.name}
                    </option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-4">
                <Input
                  id="budget-amount"
                  label="Limit"
                  type="number"
                  step="0.01"
                  min="0"
                  value={form.amount || ''}
                  onChange={(e) => setForm({ ...form, amount: Number(e.target.value) })}
                  required
                />
                <div className="flex flex-col gap-1">
                  <label htmlFor="budget-period" className="text-sm font-medium text-primary-700">
                    Period
                  </label>
                  <select
                    id="budget-period"
                    className={selectClass}
                    value={form.period}
                    onChange={(e) => setForm({ ...form, period: e.target.value as BudgetPeriod })}
                  >
                    {PERIODS.map((p) => (
                      <option key={p} value={p}>
                        {p.charAt(0) + p.slice(1).toLowerCase()}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {formError && <p className="text-sm text-negative-600">{formError}</p>}

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setShowForm(false)}>
                  Cancel
                </Button>
                <Button type="submit" loading={saving}>
                  {editingId !== null ? 'Save Changes' : 'Create Budget'}
                </Button>
              </div>
            </form>
          </Card>
        </div>
      )}
    </div>
  )
}
