import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import {
  transactionService,
  Transaction,
  TransactionType,
  TransactionPayload,
  TransactionFilters,
  PageResponse,
} from '@/services/api/transaction.service'
import { walletService, Wallet } from '@/services/api/wallet.service'
import { categoryService, Category } from '@/services/api/category.service'
import { ReceiptsModal } from '@/components/transactions/ReceiptsModal'

const TX_TYPES: TransactionType[] = ['EXPENSE', 'INCOME', 'TRANSFER']

const selectClass =
  'rounded-xl border border-white/70 bg-white/70 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft backdrop-blur focus:border-primary-500 focus:outline-none focus:ring-2 focus:ring-primary-500'

function today(): string {
  return new Date().toISOString().slice(0, 10)
}

const emptyForm = (): TransactionPayload => ({
  type: 'EXPENSE',
  walletId: 0,
  amount: 0,
  occurredOn: today(),
})

const typeStyles: Record<TransactionType, string> = {
  INCOME: 'text-positive-600',
  EXPENSE: 'text-negative-600',
  TRANSFER: 'text-primary-600',
}

// Compact icon action buttons for table rows.
const actionIcons = {
  receipt: (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4">
      <path d="M4 2v20l2-1 2 1 2-1 2 1 2-1 2 1 2-1 2 1V2l-2 1-2-1-2 1-2-1-2 1-2-1-2 1z" /><path d="M8 7h8M8 11h8M8 15h5" />
    </svg>
  ),
  edit: (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4">
      <path d="M12 20h9" /><path d="M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4z" />
    </svg>
  ),
  trash: (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4">
      <path d="M3 6h18" /><path d="M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2" /><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6" />
    </svg>
  ),
} as const

const PAGE_SIZE = 20

export function TransactionsPage() {
  const [page, setPage] = useState<PageResponse<Transaction>>({
    content: [], page: 0, size: PAGE_SIZE, totalElements: 0, totalPages: 0, last: true,
  })
  const [wallets, setWallets] = useState<Wallet[]>([])
  const [categories, setCategories] = useState<Category[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [filters, setFilters] = useState<TransactionFilters>({})
  const [currentPage, setCurrentPage] = useState(0)

  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [form, setForm] = useState<TransactionPayload>(emptyForm)
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)
  const [receiptsTxn, setReceiptsTxn] = useState<Transaction | null>(null)

  const walletCurrency = useMemo(() => {
    const map = new Map<number, string>()
    wallets.forEach((w) => map.set(w.id, w.currency))
    return map
  }, [wallets])

  const loadTransactions = async (f: TransactionFilters, p = 0) => {
    setError(null)
    try {
      setPage(await transactionService.list(f, p, PAGE_SIZE))
      setCurrentPage(p)
    } catch {
      setError('Failed to load transactions.')
    }
  }

  useEffect(() => {
    void (async () => {
      setLoading(true)
      try {
        const [w, c, t] = await Promise.all([
          walletService.list(),
          categoryService.list(),
          transactionService.list({}, 0, PAGE_SIZE),
        ])
        setWallets(w)
        setCategories(c)
        setPage(t)
      } catch {
        setError('Failed to load data.')
      } finally {
        setLoading(false)
      }
    })()
  }, [])

  // Categories eligible for the form's current type (INCOME/EXPENSE only).
  const formCategories = useMemo(
    () =>
      categories.filter(
        (c) => !c.archived && c.type === (form.type === 'INCOME' ? 'INCOME' : 'EXPENSE'),
      ),
    [categories, form.type],
  )

  const activeWallets = useMemo(() => wallets.filter((w) => !w.archived), [wallets])

  const openCreate = () => {
    setEditingId(null)
    setForm({ ...emptyForm(), walletId: activeWallets[0]?.id ?? 0 })
    setFormError(null)
    setShowForm(true)
  }

  const openEdit = (tx: Transaction) => {
    setEditingId(tx.id)
    setForm({
      type: tx.type,
      walletId: tx.walletId,
      toWalletId: tx.toWalletId,
      categoryId: tx.categoryId,
      amount: tx.amount,
      description: tx.description,
      occurredOn: tx.occurredOn,
      gstRate: tx.gstRate,
      hsnSac: tx.hsnSac,
      deductionSection: tx.deductionSection,
      businessExpense: tx.businessExpense,
      tdsAmount: tx.tdsAmount,
    })
    setFormError(null)
    setShowForm(true)
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setSaving(true)
    setFormError(null)
    try {
      const isTransfer = form.type === 'TRANSFER'
      const payload: TransactionPayload = {
        type: form.type,
        walletId: Number(form.walletId),
        amount: Number(form.amount),
        occurredOn: form.occurredOn || today(),
        description: form.description?.trim() || null,
        toWalletId: isTransfer ? Number(form.toWalletId) || null : null,
        categoryId: isTransfer ? null : form.categoryId ?? null,
        // Tax tags don't apply to transfers.
        gstRate: isTransfer ? null : form.gstRate ?? null,
        hsnSac: isTransfer ? null : form.hsnSac ?? null,
        deductionSection: isTransfer ? null : form.deductionSection ?? null,
        businessExpense: isTransfer ? false : !!form.businessExpense,
        tdsAmount: isTransfer ? null : form.tdsAmount ?? null,
      }
      if (editingId !== null) {
        await transactionService.update(editingId, payload)
      } else {
        await transactionService.create(payload)
      }
      setShowForm(false)
      // Balances changed — reload wallets and the (filtered) list.
      const [w] = await Promise.all([walletService.list(), loadTransactions(filters, currentPage)])
      setWallets(w)
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to save transaction.'
      setFormError(message)
    } finally {
      setSaving(false)
    }
  }

  const handleDelete = async (tx: Transaction) => {
    if (!window.confirm('Delete this transaction? Wallet balances will be adjusted.')) return
    try {
      await transactionService.remove(tx.id)
      const [w] = await Promise.all([walletService.list(), loadTransactions(filters, currentPage)])
      setWallets(w)
    } catch {
      setError('Failed to delete transaction.')
    }
  }

  const applyFilters = async (next: TransactionFilters) => {
    setFilters(next)
    await loadTransactions(next, 0) // reset to page 0 on filter change
  }

  const formatAmount = (tx: Transaction) => {
    const currency = walletCurrency.get(tx.walletId) ?? 'USD'
    const sign = tx.type === 'INCOME' ? '+' : tx.type === 'EXPENSE' ? '−' : ''
    try {
      return `${sign}${new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(tx.amount)}`
    } catch {
      return `${sign}${tx.amount} ${currency}`
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Transactions</h1>
          <p className="mt-1 text-sm text-primary-500">Record income, expenses, and transfers.</p>
        </div>
        <div className="flex items-center gap-2">
          <Link
            to="/smart-import"
            className="inline-flex items-center gap-2 rounded-xl border border-white/70 bg-white/75 px-4 py-2 text-sm font-medium text-primary-700 shadow-soft backdrop-blur transition-all duration-200 ease-spring hover:-translate-y-px hover:bg-white/95 hover:shadow-glass active:scale-[0.96]"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={1.75} strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4">
              <path d="M12 3v12" /><path d="m7 12 5 5 5-5" /><path d="M5 21h14" />
            </svg>
            Import from message
          </Link>
          <Button onClick={openCreate} disabled={activeWallets.length === 0}>
            New Transaction
          </Button>
        </div>
      </div>

      {activeWallets.length === 0 && !loading && (
        <Card className="border-warning-500/30 bg-warning-50/80">
          <p className="text-sm text-warning-600">
            Create a wallet first — transactions need a wallet to record against.
          </p>
        </Card>
      )}

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {/* Filters */}
      <Card>
        <div className="flex flex-wrap items-end gap-3">
          <div className="flex flex-col gap-1">
            <label className="text-xs font-medium text-primary-500">Type</label>
            <select
              className={selectClass}
              value={filters.type ?? ''}
              onChange={(e) =>
                applyFilters({ ...filters, type: (e.target.value || undefined) as TransactionType | undefined })
              }
            >
              <option value="">All</option>
              {TX_TYPES.map((t) => (
                <option key={t} value={t}>
                  {t.charAt(0) + t.slice(1).toLowerCase()}
                </option>
              ))}
            </select>
          </div>
          <div className="flex flex-col gap-1">
            <label className="text-xs font-medium text-primary-500">Wallet</label>
            <select
              className={selectClass}
              value={filters.walletId ?? ''}
              onChange={(e) =>
                applyFilters({ ...filters, walletId: e.target.value ? Number(e.target.value) : undefined })
              }
            >
              <option value="">All</option>
              {wallets.map((w) => (
                <option key={w.id} value={w.id}>
                  {w.name}
                </option>
              ))}
            </select>
          </div>
          <div className="flex flex-col gap-1">
            <label className="text-xs font-medium text-primary-500">From</label>
            <input
              type="date"
              className={selectClass}
              value={filters.from ?? ''}
              onChange={(e) => applyFilters({ ...filters, from: e.target.value || undefined })}
            />
          </div>
          <div className="flex flex-col gap-1">
            <label className="text-xs font-medium text-primary-500">To</label>
            <input
              type="date"
              className={selectClass}
              value={filters.to ?? ''}
              onChange={(e) => applyFilters({ ...filters, to: e.target.value || undefined })}
            />
          </div>
          {(filters.type || filters.walletId || filters.from || filters.to) && (
            <Button variant="ghost" size="sm" onClick={() => applyFilters({})}>
              Clear
            </Button>
          )}
        </div>
      </Card>

      {/* List */}
      {loading ? (
        <p className="text-sm text-primary-400">Loading transactions…</p>
      ) : page.content.length === 0 ? (
        <Card>
          <p className="text-sm text-primary-400">No transactions match the current filters.</p>
        </Card>
      ) : (
        <>
          <Card padding={false} className="overflow-hidden">
            <div className="overflow-x-auto">
            <table className="w-full min-w-[640px] text-sm">
              <thead>
                <tr className="border-b border-white/60 text-left text-xs uppercase tracking-wider text-primary-400">
                  <th className="px-4 py-3 font-semibold">Date</th>
                  <th className="px-4 py-3 font-semibold">Description</th>
                  <th className="px-4 py-3 font-semibold">Category</th>
                  <th className="px-4 py-3 font-semibold">Wallet</th>
                  <th className="px-4 py-3 text-right font-semibold">Amount</th>
                  <th className="px-4 py-3 text-right font-semibold">Actions</th>
                </tr>
              </thead>
              <tbody>
                {page.content.map((tx) => (
                  <tr key={tx.id} className="border-b border-white/40 transition-colors last:border-0 hover:bg-white/50">
                    <td className="px-4 py-3 tabular-nums text-primary-500">{tx.occurredOn}</td>
                    <td className="px-4 py-3 font-medium text-primary-900">{tx.description || '—'}</td>
                    <td className="px-4 py-3 text-primary-500">
                      {tx.type === 'TRANSFER' ? `→ ${tx.toWalletName ?? ''}` : tx.categoryName || '—'}
                    </td>
                    <td className="px-4 py-3 text-primary-500">{tx.walletName}</td>
                    <td className={`px-4 py-3 text-right font-semibold tabular-nums ${typeStyles[tx.type]}`}>
                      {formatAmount(tx)}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center justify-end gap-1">
                        <button
                          onClick={() => setReceiptsTxn(tx)}
                          aria-label="View receipts"
                          title="Receipts"
                          className="flex h-8 w-8 cursor-pointer items-center justify-center rounded-lg text-primary-400 transition-colors hover:bg-primary-50 hover:text-primary-700"
                        >
                          {actionIcons.receipt}
                        </button>
                        <button
                          onClick={() => openEdit(tx)}
                          aria-label="Edit transaction"
                          title="Edit"
                          className="flex h-8 w-8 cursor-pointer items-center justify-center rounded-lg text-primary-400 transition-colors hover:bg-primary-50 hover:text-primary-700"
                        >
                          {actionIcons.edit}
                        </button>
                        <button
                          onClick={() => handleDelete(tx)}
                          aria-label="Delete transaction"
                          title="Delete"
                          className="flex h-8 w-8 cursor-pointer items-center justify-center rounded-lg text-primary-400 transition-colors hover:bg-negative-50 hover:text-negative-600"
                        >
                          {actionIcons.trash}
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            </div>
          </Card>

          {/* Pagination controls */}
          {page.totalPages > 1 && (
            <div className="flex items-center justify-between text-sm text-primary-500">
              <span className="tabular-nums">
                Showing {currentPage * PAGE_SIZE + 1}–
                {Math.min((currentPage + 1) * PAGE_SIZE, page.totalElements)} of{' '}
                {page.totalElements} transactions
              </span>
              <div className="flex gap-2">
                <Button
                  variant="secondary"
                  size="sm"
                  disabled={currentPage === 0}
                  onClick={() => loadTransactions(filters, currentPage - 1)}
                >
                  Previous
                </Button>
                <span className="flex items-center px-2 font-medium tabular-nums text-primary-700">
                  {currentPage + 1} / {page.totalPages}
                </span>
                <Button
                  variant="secondary"
                  size="sm"
                  disabled={page.last}
                  onClick={() => loadTransactions(filters, currentPage + 1)}
                >
                  Next
                </Button>
              </div>
            </div>
          )}
        </>
      )}

      {/* Form modal */}
      {showForm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-900/40 p-4 backdrop-blur-sm">
          <Card className="glass-strong w-full max-w-md">
            <h2 className="mb-4 text-lg font-semibold text-primary-900">
              {editingId !== null ? 'Edit Transaction' : 'New Transaction'}
            </h2>
            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="flex flex-col gap-1">
                <label htmlFor="tx-type" className="text-sm font-medium text-primary-700">
                  Type
                </label>
                <select
                  id="tx-type"
                  className={selectClass}
                  value={form.type}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      type: e.target.value as TransactionType,
                      categoryId: null,
                      toWalletId: null,
                    })
                  }
                >
                  {TX_TYPES.map((t) => (
                    <option key={t} value={t}>
                      {t.charAt(0) + t.slice(1).toLowerCase()}
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex flex-col gap-1">
                <label htmlFor="tx-wallet" className="text-sm font-medium text-primary-700">
                  {form.type === 'TRANSFER' ? 'From wallet' : 'Wallet'}
                </label>
                <select
                  id="tx-wallet"
                  className={selectClass}
                  value={form.walletId || ''}
                  onChange={(e) => setForm({ ...form, walletId: Number(e.target.value) })}
                  required
                >
                  <option value="" disabled>
                    Select a wallet
                  </option>
                  {activeWallets.map((w) => (
                    <option key={w.id} value={w.id}>
                      {w.name} ({w.currency})
                    </option>
                  ))}
                </select>
              </div>

              {form.type === 'TRANSFER' ? (
                <div className="flex flex-col gap-1">
                  <label htmlFor="tx-to-wallet" className="text-sm font-medium text-primary-700">
                    To wallet
                  </label>
                  <select
                    id="tx-to-wallet"
                    className={selectClass}
                    value={form.toWalletId || ''}
                    onChange={(e) => setForm({ ...form, toWalletId: Number(e.target.value) })}
                    required
                  >
                    <option value="" disabled>
                      Select a wallet
                    </option>
                    {activeWallets
                      .filter((w) => w.id !== Number(form.walletId))
                      .map((w) => (
                        <option key={w.id} value={w.id}>
                          {w.name} ({w.currency})
                        </option>
                      ))}
                  </select>
                </div>
              ) : (
                <div className="flex flex-col gap-1">
                  <label htmlFor="tx-category" className="text-sm font-medium text-primary-700">
                    Category (optional)
                  </label>
                  <select
                    id="tx-category"
                    className={selectClass}
                    value={form.categoryId ?? ''}
                    onChange={(e) => {
                      const id = e.target.value ? Number(e.target.value) : null
                      const cat = id ? categories.find((c) => c.id === id) : null
                      // Pre-fill the tax tags from the category's defaults (user can still override).
                      setForm({
                        ...form,
                        categoryId: id,
                        ...(cat
                          ? { gstRate: cat.gstRate, hsnSac: cat.hsnSac, deductionSection: cat.deductionSection }
                          : {}),
                      })
                    }}
                  >
                    <option value="">Uncategorized</option>
                    {formCategories.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.parentId ? '— ' : ''}
                        {c.name}
                      </option>
                    ))}
                  </select>
                </div>
              )}

              <div className="grid grid-cols-2 gap-4">
                <Input
                  id="tx-amount"
                  label="Amount"
                  type="number"
                  step="0.01"
                  min="0"
                  value={form.amount || ''}
                  onChange={(e) => setForm({ ...form, amount: Number(e.target.value) })}
                  required
                />
                <Input
                  id="tx-date"
                  label="Date"
                  type="date"
                  value={form.occurredOn ?? today()}
                  onChange={(e) => setForm({ ...form, occurredOn: e.target.value })}
                  required
                />
              </div>

              <Input
                id="tx-description"
                label="Description (optional)"
                value={form.description ?? ''}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                maxLength={255}
              />

              {form.type !== 'TRANSFER' && (
                <div className="rounded-xl border border-primary-100 bg-primary-50/40 p-3">
                  <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-primary-500">
                    Tax / GST (optional)
                  </p>
                  <div className="grid grid-cols-2 gap-3">
                    <Input
                      id="tx-gst"
                      label="GST rate %"
                      type="number"
                      step="0.01"
                      min={0}
                      max={100}
                      placeholder="18"
                      value={form.gstRate ?? ''}
                      onChange={(e) => setForm({ ...form, gstRate: e.target.value === '' ? null : Number(e.target.value) })}
                    />
                    <Input
                      id="tx-hsn"
                      label="HSN / SAC"
                      placeholder="998314"
                      value={form.hsnSac ?? ''}
                      onChange={(e) => setForm({ ...form, hsnSac: e.target.value || null })}
                      maxLength={20}
                    />
                  </div>
                  <div className="mt-3 grid grid-cols-2 gap-3">
                    {form.type === 'EXPENSE' && (
                      <Input
                        id="tx-section"
                        label="Deduction section (e.g. 80C)"
                        placeholder="80C"
                        value={form.deductionSection ?? ''}
                        onChange={(e) => setForm({ ...form, deductionSection: e.target.value.toUpperCase() || null })}
                        maxLength={20}
                      />
                    )}
                    <Input
                      id="tx-tds"
                      label={form.type === 'INCOME' ? 'TDS deducted (credit)' : 'TDS deducted'}
                      type="number"
                      step="0.01"
                      min={0}
                      placeholder="0"
                      value={form.tdsAmount ?? ''}
                      onChange={(e) => setForm({ ...form, tdsAmount: e.target.value === '' ? null : Number(e.target.value) })}
                    />
                  </div>
                  <label className="mt-3 flex cursor-pointer items-center gap-2 text-sm text-primary-700">
                    <input
                      type="checkbox"
                      checked={!!form.businessExpense}
                      onChange={(e) => setForm({ ...form, businessExpense: e.target.checked })}
                      className="h-4 w-4 rounded border-primary-300 text-primary-600 focus:ring-primary-500"
                    />
                    Business {form.type === 'INCOME' ? 'income' : 'expense'} (not personal)
                  </label>
                </div>
              )}

              {formError && <p className="text-sm text-negative-600">{formError}</p>}

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setShowForm(false)}>
                  Cancel
                </Button>
                <Button type="submit" loading={saving}>
                  {editingId !== null ? 'Save Changes' : 'Create Transaction'}
                </Button>
              </div>
            </form>
          </Card>
        </div>
      )}

      {/* Receipts modal */}
      {receiptsTxn && (
        <ReceiptsModal
          transactionId={receiptsTxn.id}
          transactionLabel={`${receiptsTxn.occurredOn} · ${
            receiptsTxn.description || receiptsTxn.categoryName || receiptsTxn.walletName || receiptsTxn.type
          }`}
          onClose={() => setReceiptsTxn(null)}
        />
      )}
    </div>
  )
}
