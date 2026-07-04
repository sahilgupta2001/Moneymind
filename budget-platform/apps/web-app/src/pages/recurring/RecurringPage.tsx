import { useEffect, useMemo, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import {
  recurringService,
  RecurringTransaction,
  RecurringPayload,
  TransactionType,
  RecurrenceFrequency,
} from '@/services/api/recurring.service'
import { walletService, Wallet } from '@/services/api/wallet.service'
import { categoryService, Category } from '@/services/api/category.service'

const FREQUENCIES: RecurrenceFrequency[] = ['DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY']
const UNIT: Record<RecurrenceFrequency, string> = {
  DAILY: 'day', WEEKLY: 'week', MONTHLY: 'month', YEARLY: 'year',
}

function cadence(r: RecurringTransaction): string {
  const unit = UNIT[r.frequency]
  return r.intervalCount === 1 ? `Every ${unit}` : `Every ${r.intervalCount} ${unit}s`
}

function readError(err: unknown, fallback: string): string {
  return (err as { response?: { data?: { message?: string } } })?.response?.data?.message ?? fallback
}

const emptyForm = {
  type: 'EXPENSE' as TransactionType,
  walletId: '',
  toWalletId: '',
  categoryId: '',
  amount: '',
  description: '',
  frequency: 'MONTHLY' as RecurrenceFrequency,
  intervalCount: '1',
  startDate: new Date().toISOString().slice(0, 10),
  endDate: '',
}

const selectClass =
  'rounded-xl border border-white/70 bg-white/70 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500'

export function RecurringPage() {
  const [items, setItems] = useState<RecurringTransaction[]>([])
  const [wallets, setWallets] = useState<Wallet[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [form, setForm] = useState(emptyForm)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)
  const [running, setRunning] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)

  const load = () => {
    recurringService.list().then(setItems).catch(() => setError('Failed to load recurring transactions.'))
  }

  useEffect(() => {
    load()
    walletService.list().then((w) => setWallets(w.filter((x) => !x.archived))).catch(() => {})
    categoryService.list().then((c) => setCategories(c.filter((x) => !x.archived))).catch(() => {})
  }, [])

  const isTransfer = form.type === 'TRANSFER'
  const eligibleCategories = useMemo(
    () => categories.filter((c) => c.type === form.type),
    [categories, form.type],
  )

  const set = (patch: Partial<typeof form>) => { setForm((f) => ({ ...f, ...patch })); setNotice(null) }

  const resetForm = () => { setForm(emptyForm); setEditingId(null); setError(null) }

  const startEdit = (r: RecurringTransaction) => {
    setEditingId(r.id)
    setError(null)
    setForm({
      type: r.type,
      walletId: String(r.walletId),
      toWalletId: r.toWalletId ? String(r.toWalletId) : '',
      categoryId: r.categoryId ? String(r.categoryId) : '',
      amount: String(r.amount),
      description: r.description ?? '',
      frequency: r.frequency,
      intervalCount: String(r.intervalCount),
      startDate: r.startDate,
      endDate: r.endDate ?? '',
    })
  }

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (!form.walletId) { setError('Please choose a wallet.'); return }
    const payload: RecurringPayload = {
      type: form.type,
      walletId: Number(form.walletId),
      toWalletId: isTransfer ? Number(form.toWalletId) : null,
      categoryId: isTransfer || !form.categoryId ? null : Number(form.categoryId),
      amount: Number(form.amount),
      description: form.description.trim() || null,
      frequency: form.frequency,
      intervalCount: Number(form.intervalCount) || 1,
      startDate: form.startDate,
      endDate: form.endDate || null,
    }
    setSaving(true)
    setError(null)
    try {
      if (editingId) await recurringService.update(editingId, payload)
      else await recurringService.create(payload)
      resetForm()
      load()
    } catch (err) {
      setError(readError(err, 'Failed to save the recurring transaction.'))
    } finally {
      setSaving(false)
    }
  }

  const remove = async (id: number) => {
    if (!confirm('Delete this recurring transaction? Already-generated transactions are kept.')) return
    try {
      await recurringService.remove(id)
      if (editingId === id) resetForm()
      load()
    } catch (err) {
      setError(readError(err, 'Failed to delete.'))
    }
  }

  const runNow = async () => {
    setRunning(true)
    setNotice(null)
    try {
      const { generated } = await recurringService.run()
      setNotice(generated > 0
        ? `Generated ${generated} transaction${generated === 1 ? '' : 's'}.`
        : 'Nothing due right now.')
      load()
    } catch (err) {
      setError(readError(err, 'Failed to run.'))
    } finally {
      setRunning(false)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Recurring Transactions</h1>
          <p className="mt-1 text-sm text-primary-500">
            Templates that auto-create transactions on a schedule. They also run automatically each day.
          </p>
        </div>
        <Button type="button" variant="secondary" onClick={runNow} loading={running}>Run due now</Button>
      </div>

      {notice && <p className="rounded-lg bg-primary-50 px-3 py-2 text-sm text-primary-700">{notice}</p>}

      <Card>
        <h2 className="mb-4 text-base font-semibold text-primary-700">
          {editingId ? 'Edit recurring transaction' : 'New recurring transaction'}
        </h2>
        <form onSubmit={submit} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div className="flex flex-col gap-1">
            <label className="text-sm font-medium text-primary-700">Type</label>
            <select className={selectClass} value={form.type}
              onChange={(e) => set({ type: e.target.value as TransactionType, categoryId: '', toWalletId: '' })}>
              <option value="EXPENSE">Expense</option>
              <option value="INCOME">Income</option>
              <option value="TRANSFER">Transfer</option>
            </select>
          </div>

          <Input id="amount" label="Amount" type="number" min="0.01" step="0.01" required
            value={form.amount} onChange={(e) => set({ amount: e.target.value })} />

          <div className="flex flex-col gap-1">
            <label className="text-sm font-medium text-primary-700">{isTransfer ? 'From wallet' : 'Wallet'}</label>
            <select className={selectClass} value={form.walletId} required
              onChange={(e) => set({ walletId: e.target.value })}>
              <option value="">Select…</option>
              {wallets.map((w) => <option key={w.id} value={w.id}>{w.name}</option>)}
            </select>
          </div>

          {isTransfer ? (
            <div className="flex flex-col gap-1">
              <label className="text-sm font-medium text-primary-700">To wallet</label>
              <select className={selectClass} value={form.toWalletId} required
                onChange={(e) => set({ toWalletId: e.target.value })}>
                <option value="">Select…</option>
                {wallets.filter((w) => String(w.id) !== form.walletId)
                  .map((w) => <option key={w.id} value={w.id}>{w.name}</option>)}
              </select>
            </div>
          ) : (
            <div className="flex flex-col gap-1">
              <label className="text-sm font-medium text-primary-700">Category (optional)</label>
              <select className={selectClass} value={form.categoryId}
                onChange={(e) => set({ categoryId: e.target.value })}>
                <option value="">None</option>
                {eligibleCategories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </div>
          )}

          <div className="flex flex-col gap-1">
            <label className="text-sm font-medium text-primary-700">Frequency</label>
            <select className={selectClass} value={form.frequency}
              onChange={(e) => set({ frequency: e.target.value as RecurrenceFrequency })}>
              {FREQUENCIES.map((f) => <option key={f} value={f}>{f.charAt(0) + f.slice(1).toLowerCase()}</option>)}
            </select>
          </div>

          <Input id="interval" label={`Every N ${UNIT[form.frequency]}s`} type="number" min="1" step="1"
            value={form.intervalCount} onChange={(e) => set({ intervalCount: e.target.value })} />

          <Input id="startDate" label="Start date" type="date" required
            value={form.startDate} onChange={(e) => set({ startDate: e.target.value })} />

          <Input id="endDate" label="End date (optional)" type="date"
            value={form.endDate} onChange={(e) => set({ endDate: e.target.value })} />

          <Input id="description" label="Description (optional)"
            value={form.description} onChange={(e) => set({ description: e.target.value })} />

          {error && <p className="text-sm text-negative-600 sm:col-span-2">{error}</p>}

          <div className="flex gap-2 sm:col-span-2">
            <Button type="submit" loading={saving}>{editingId ? 'Save changes' : 'Create'}</Button>
            {editingId && <Button type="button" variant="secondary" onClick={resetForm}>Cancel</Button>}
          </div>
        </form>
      </Card>

      <Card>
        <h2 className="mb-4 text-base font-semibold text-primary-700">Your schedules</h2>
        {items.length === 0 ? (
          <p className="text-sm text-primary-400">No recurring transactions yet. Create one above.</p>
        ) : (
          <ul className="divide-y divide-white/60">
            {items.map((r) => (
              <li key={r.id} className="flex items-center justify-between gap-4 py-3">
                <div className="min-w-0">
                  <p className="truncate text-sm font-medium text-primary-900">
                    {r.description || r.categoryName || r.type}
                    {!r.active && <span className="ml-2 text-xs text-primary-400">(ended)</span>}
                  </p>
                  <p className="text-xs text-primary-500">
                    {r.type} · {cadence(r)} · {r.walletName ?? '—'}
                    {r.toWalletName && ` → ${r.toWalletName}`} · next {r.nextRunDate}
                  </p>
                </div>
                <div className="flex items-center gap-3">
                  <span className="text-sm font-semibold text-primary-800">{r.amount.toFixed(2)}</span>
                  <button className="text-xs font-medium text-primary-600 hover:text-gold-600" onClick={() => startEdit(r)}>Edit</button>
                  <button className="text-xs font-medium text-negative-600 hover:text-negative-700" onClick={() => remove(r.id)}>Delete</button>
                </div>
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  )
}
