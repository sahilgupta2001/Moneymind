import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { goalService, Goal, GoalPayload } from '@/services/api/goal.service'
import { walletService, Wallet } from '@/services/api/wallet.service'

const emptyForm = (): GoalPayload => ({ name: '', targetAmount: 0, targetDate: null })

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

export function GoalsPage() {
  const [goals, setGoals] = useState<Goal[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [form, setForm] = useState<GoalPayload>(emptyForm)
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const [wallets, setWallets] = useState<Wallet[]>([])

  const [contributeGoal, setContributeGoal] = useState<Goal | null>(null)
  const [contributeAmount, setContributeAmount] = useState<number>(0)
  const [contributeWalletId, setContributeWalletId] = useState<number | ''>('')
  const [contributing, setContributing] = useState(false)
  const [contributeError, setContributeError] = useState<string | null>(null)

  const load = async () => {
    setError(null)
    try {
      setGoals(await goalService.list())
    } catch {
      setError('Failed to load goals.')
    }
  }

  useEffect(() => {
    void (async () => {
      setLoading(true)
      await Promise.all([
        load(),
        walletService.list().then(setWallets).catch(() => {}),
      ])
      setLoading(false)
    })()
  }, [])

  const openCreate = () => {
    setEditingId(null)
    setForm(emptyForm())
    setFormError(null)
    setShowForm(true)
  }

  const openEdit = (goal: Goal) => {
    setEditingId(goal.id)
    setForm({ name: goal.name, targetAmount: goal.targetAmount, targetDate: goal.targetDate })
    setFormError(null)
    setShowForm(true)
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!form.name.trim()) {
      setFormError('Please enter a name.')
      return
    }
    setSaving(true)
    setFormError(null)
    try {
      const payload: GoalPayload = {
        name: form.name.trim(),
        targetAmount: Number(form.targetAmount),
        targetDate: form.targetDate || null,
      }
      if (editingId !== null) {
        await goalService.update(editingId, payload)
      } else {
        await goalService.create(payload)
      }
      setShowForm(false)
      await load()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to save goal.'
      setFormError(message)
    } finally {
      setSaving(false)
    }
  }

  const openContribute = (goal: Goal) => {
    setContributeGoal(goal)
    setContributeAmount(0)
    setContributeWalletId('')
    setContributeError(null)
  }

  const handleContribute = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!contributeGoal) return
    if (!contributeAmount) {
      setContributeError('Enter an amount.')
      return
    }
    setContributing(true)
    setContributeError(null)
    try {
      await goalService.contribute(
        contributeGoal.id,
        Number(contributeAmount),
        contributeWalletId !== '' ? Number(contributeWalletId) : undefined,
      )
      setContributeGoal(null)
      await load()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to update savings.'
      setContributeError(message)
    } finally {
      setContributing(false)
    }
  }

  const handleDelete = async (goal: Goal) => {
    if (!window.confirm(`Delete the goal "${goal.name}"?`)) return
    try {
      await goalService.remove(goal.id)
      await load()
    } catch {
      setError('Failed to delete goal.')
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Goals</h1>
          <p className="mt-1 text-sm text-primary-500">Set savings targets and track your progress.</p>
        </div>
        <Button onClick={openCreate}>New Goal</Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {loading ? (
        <p className="text-sm text-primary-400">Loading goals…</p>
      ) : goals.length === 0 ? (
        <Card>
          <p className="text-sm text-primary-400">No goals yet. Create one to start saving toward something.</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {goals.map((goal) => {
            const pct = goal.targetAmount > 0 ? (goal.currentAmount / goal.targetAmount) * 100 : 0
            return (
              <Card key={goal.id}>
                <div className="flex items-start justify-between">
                  <div>
                    <h2 className="text-base font-semibold text-primary-900">{goal.name}</h2>
                    <p className="text-xs text-primary-400">
                      {goal.targetDate ? `Target by ${goal.targetDate}` : 'No deadline'}
                    </p>
                  </div>
                  {goal.achieved && (
                    <span className="rounded-full bg-green-100 px-2 py-0.5 text-xs font-medium text-positive-700">
                      Achieved
                    </span>
                  )}
                </div>

                <div className="mt-4">
                  <div className="mb-1 flex justify-between text-sm">
                    <span className="text-primary-500">
                      {money(goal.currentAmount)} of {money(goal.targetAmount)}
                    </span>
                    <span className={goal.achieved ? 'font-medium text-positive-600' : 'text-primary-500'}>
                      {goal.achieved ? 'Complete' : `${money(goal.remaining)} to go`}
                    </span>
                  </div>
                  <div className="h-2 w-full overflow-hidden rounded-full bg-primary-100/60">
                    <div
                      className={`h-full rounded-full ${goal.achieved ? 'bg-positive-500' : 'bg-primary-500'}`}
                      style={{ width: `${Math.min(pct, 100)}%` }}
                    />
                  </div>
                </div>

                <div className="mt-4 flex justify-end gap-1">
                  <Button variant="secondary" size="sm" onClick={() => openContribute(goal)}>
                    Add Funds
                  </Button>
                  <Button variant="ghost" size="sm" onClick={() => openEdit(goal)}>
                    Edit
                  </Button>
                  <Button variant="ghost" size="sm" className="!text-negative-600 hover:!bg-negative-50" onClick={() => handleDelete(goal)}>
                    Delete
                  </Button>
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
              {editingId !== null ? 'Edit Goal' : 'New Goal'}
            </h2>
            <form onSubmit={handleSubmit} className="space-y-4">
              <Input
                id="goal-name"
                label="Name"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                placeholder="e.g. Emergency Fund"
                required
              />
              <div className="grid grid-cols-2 gap-4">
                <Input
                  id="goal-target"
                  label="Target Amount"
                  type="number"
                  step="0.01"
                  min="0"
                  value={form.targetAmount || ''}
                  onChange={(e) => setForm({ ...form, targetAmount: Number(e.target.value) })}
                  required
                />
                <Input
                  id="goal-date"
                  label="Target Date"
                  type="date"
                  value={form.targetDate ?? ''}
                  onChange={(e) => setForm({ ...form, targetDate: e.target.value || null })}
                />
              </div>

              {formError && <p className="text-sm text-negative-600">{formError}</p>}

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setShowForm(false)}>
                  Cancel
                </Button>
                <Button type="submit" loading={saving}>
                  {editingId !== null ? 'Save Changes' : 'Create Goal'}
                </Button>
              </div>
            </form>
          </Card>
        </div>
      )}

      {contributeGoal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-900/40 backdrop-blur-sm p-4">
          <Card className="w-full max-w-sm">
            <h2 className="mb-1 text-lg font-semibold text-primary-900">Add Funds</h2>
            <p className="mb-4 text-sm text-primary-500">
              {contributeGoal.name} · {money(contributeGoal.currentAmount)} saved
            </p>
            <form onSubmit={handleContribute} className="space-y-4">
              <Input
                id="contribute-amount"
                label="Amount (use a negative value to withdraw)"
                type="number"
                step="0.01"
                value={contributeAmount || ''}
                onChange={(e) => setContributeAmount(Number(e.target.value))}
                required
                autoFocus
              />

              {wallets.filter((w) => !w.archived).length > 0 && (
                <div>
                  <label htmlFor="contribute-wallet" className="block text-sm font-medium text-primary-700 mb-1">
                    Deduct from wallet <span className="font-normal text-primary-400">(optional)</span>
                  </label>
                  <select
                    id="contribute-wallet"
                    value={contributeWalletId}
                    onChange={(e) => setContributeWalletId(e.target.value === '' ? '' : Number(e.target.value))}
                    className="w-full rounded-lg border border-white/70 bg-white px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-primary-500"
                  >
                    <option value="">— none —</option>
                    {wallets.filter((w) => !w.archived).map((w) => (
                      <option key={w.id} value={w.id}>
                        {w.name} ({w.currency} {new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(w.balance)})
                      </option>
                    ))}
                  </select>
                </div>
              )}

              {contributeError && <p className="text-sm text-negative-600">{contributeError}</p>}

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setContributeGoal(null)}>
                  Cancel
                </Button>
                <Button type="submit" loading={contributing}>
                  Save
                </Button>
              </div>
            </form>
          </Card>
        </div>
      )}
    </div>
  )
}
