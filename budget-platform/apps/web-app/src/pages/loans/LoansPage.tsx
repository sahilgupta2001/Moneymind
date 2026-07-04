import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { loanService, Loan, LoanPayload } from '@/services/api/loan.service'

function todayIso(): string {
  const now = new Date()
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}

const emptyForm = (): LoanPayload => ({
  borrower: '',
  amount: 0,
  lentDate: todayIso(),
  dueDate: null,
  notes: '',
})

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

type DisplayStatus = 'OVERDUE' | 'OUTSTANDING' | 'PARTIAL' | 'REPAID'

function getDisplayStatus(loan: Loan, today: string): DisplayStatus {
  if (loan.status === 'REPAID') return 'REPAID'
  if (loan.dueDate && loan.dueDate < today) return 'OVERDUE'
  return loan.status as 'OUTSTANDING' | 'PARTIAL'
}

function daysOverdue(dueDate: string, today: string): number {
  return Math.floor((Date.parse(today) - Date.parse(dueDate)) / 86_400_000)
}

const displayBadge: Record<DisplayStatus, string> = {
  OVERDUE:     'bg-red-100 text-negative-700',
  OUTSTANDING: 'bg-amber-100 text-warning-600',
  PARTIAL:     'bg-blue-100 text-primary-700',
  REPAID:      'bg-green-100 text-positive-700',
}

const displayLabel: Record<DisplayStatus, string> = {
  OVERDUE:     'Overdue',
  OUTSTANDING: 'Outstanding',
  PARTIAL:     'Part Repaid',
  REPAID:      'Settled',
}

const progressColor: Record<DisplayStatus, string> = {
  OVERDUE:     'bg-negative-500',
  OUTSTANDING: 'bg-warning-500',
  PARTIAL:     'bg-primary-500',
  REPAID:      'bg-positive-500',
}

export function LoansPage() {
  const [loans, setLoans] = useState<Loan[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [showForm, setShowForm] = useState(false)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [form, setForm] = useState<LoanPayload>(emptyForm)
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState<string | null>(null)

  const [repayLoan, setRepayLoan] = useState<Loan | null>(null)
  const [repayAmount, setRepayAmount] = useState<number>(0)
  const [repaying, setRepaying] = useState(false)
  const [repayError, setRepayError] = useState<string | null>(null)

  const load = async () => {
    setError(null)
    try {
      setLoans(await loanService.list())
    } catch {
      setError('Failed to load loans.')
    }
  }

  useEffect(() => {
    void (async () => {
      setLoading(true)
      await load()
      setLoading(false)
    })()
  }, [])

  const openCreate = () => {
    setEditingId(null)
    setForm(emptyForm())
    setFormError(null)
    setShowForm(true)
  }

  const openEdit = (loan: Loan) => {
    setEditingId(loan.id)
    setForm({
      borrower: loan.borrower,
      amount: loan.amount,
      lentDate: loan.lentDate,
      dueDate: loan.dueDate,
      notes: loan.notes ?? '',
    })
    setFormError(null)
    setShowForm(true)
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!form.borrower.trim()) {
      setFormError('Please enter a borrower name.')
      return
    }
    setSaving(true)
    setFormError(null)
    try {
      const payload: LoanPayload = {
        borrower: form.borrower.trim(),
        amount: Number(form.amount),
        lentDate: form.lentDate,
        dueDate: form.dueDate || null,
        notes: form.notes?.trim() || null,
      }
      if (editingId !== null) {
        await loanService.update(editingId, payload)
      } else {
        await loanService.create(payload)
      }
      setShowForm(false)
      await load()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to save loan.'
      setFormError(message)
    } finally {
      setSaving(false)
    }
  }

  const openRepay = (loan: Loan) => {
    setRepayLoan(loan)
    setRepayAmount(0)
    setRepayError(null)
  }

  const handleRepay = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!repayLoan) return
    if (!repayAmount || repayAmount <= 0) {
      setRepayError('Enter a positive amount.')
      return
    }
    setRepaying(true)
    setRepayError(null)
    try {
      await loanService.repay(repayLoan.id, Number(repayAmount))
      setRepayLoan(null)
      await load()
    } catch (err: unknown) {
      const message =
        (err as { response?: { data?: { message?: string } } })?.response?.data?.message ??
        'Failed to record repayment.'
      setRepayError(message)
    } finally {
      setRepaying(false)
    }
  }

  const handleDelete = async (loan: Loan) => {
    if (!window.confirm(`Delete the loan to "${loan.borrower}"?`)) return
    try {
      await loanService.remove(loan.id)
      await load()
    } catch {
      setError('Failed to delete loan.')
    }
  }

  const today = todayIso()
  const totalOutstanding = loans.reduce((sum, l) => sum + l.outstanding, 0)
  const overdueCount = loans.filter((l) => getDisplayStatus(l, today) === 'OVERDUE').length

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Loans &amp; Receivables</h1>
          <p className="mt-1 text-sm text-primary-500">Track money you've lent and repayments owed to you.</p>
        </div>
        <Button onClick={openCreate}>New Loan</Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {!loading && loans.length > 0 && (
        <Card>
          <div className="flex items-end justify-between">
            <div>
              <p className="text-sm font-medium text-primary-500">Total Outstanding</p>
              <p className="mt-1 text-3xl font-bold text-primary-900">{money(totalOutstanding)}</p>
              <p className="mt-1 text-xs text-primary-400">Across {loans.length} loan{loans.length === 1 ? '' : 's'}</p>
            </div>
            {overdueCount > 0 && (
              <div className="rounded-lg bg-negative-50/80 px-3 py-2 text-right">
                <p className="text-lg font-bold text-negative-600">{overdueCount}</p>
                <p className="text-xs font-medium text-negative-500">overdue</p>
              </div>
            )}
          </div>
        </Card>
      )}

      {loading ? (
        <p className="text-sm text-primary-400">Loading loans…</p>
      ) : loans.length === 0 ? (
        <Card>
          <p className="text-sm text-primary-400">No loans yet. Record money you've lent to track repayments.</p>
        </Card>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          {loans.map((loan) => {
            const pct = loan.amount > 0 ? (loan.repaid / loan.amount) * 100 : 0
            const isRepaid = loan.status === 'REPAID'
            const ds = getDisplayStatus(loan, today)
            const overdueDays = ds === 'OVERDUE' && loan.dueDate ? daysOverdue(loan.dueDate, today) : 0
            return (
              <Card key={loan.id}>
                <div className="flex items-start justify-between">
                  <div>
                    <h2 className="text-base font-semibold text-primary-900">{loan.borrower}</h2>
                    <p className="text-xs text-primary-400">
                      Lent {loan.lentDate}
                      {loan.dueDate ? ` · due ${loan.dueDate}` : ''}
                    </p>
                    {ds === 'OVERDUE' && (
                      <p className="mt-0.5 text-xs font-medium text-negative-500">
                        {overdueDays} day{overdueDays === 1 ? '' : 's'} overdue
                      </p>
                    )}
                  </div>
                  <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${displayBadge[ds]}`}>
                    {displayLabel[ds]}
                  </span>
                </div>

                {loan.notes && <p className="mt-2 text-sm text-primary-500">{loan.notes}</p>}

                <div className="mt-4">
                  <div className="mb-1 flex justify-between text-sm">
                    <span className="text-primary-500">
                      {money(loan.repaid)} of {money(loan.amount)} repaid
                    </span>
                    <span className={isRepaid ? 'font-medium text-positive-600' : ds === 'OVERDUE' ? 'font-medium text-negative-600' : 'text-primary-500'}>
                      {isRepaid ? 'Settled' : `${money(loan.outstanding)} owed`}
                    </span>
                  </div>
                  <div className="h-2 w-full overflow-hidden rounded-full bg-primary-100/60">
                    <div
                      className={`h-full rounded-full ${progressColor[ds]}`}
                      style={{ width: `${Math.min(pct, 100)}%` }}
                    />
                  </div>
                </div>

                <div className="mt-4 flex justify-end gap-1">
                  {!isRepaid && (
                    <Button variant="secondary" size="sm" onClick={() => openRepay(loan)}>
                      Record Repayment
                    </Button>
                  )}
                  <Button variant="ghost" size="sm" onClick={() => openEdit(loan)}>
                    Edit
                  </Button>
                  <Button variant="ghost" size="sm" className="!text-negative-600 hover:!bg-negative-50" onClick={() => handleDelete(loan)}>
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
              {editingId !== null ? 'Edit Loan' : 'New Loan'}
            </h2>
            <form onSubmit={handleSubmit} className="space-y-4">
              <Input
                id="loan-borrower"
                label="Borrower"
                value={form.borrower}
                onChange={(e) => setForm({ ...form, borrower: e.target.value })}
                placeholder="e.g. Rahul"
                required
              />
              <Input
                id="loan-amount"
                label="Amount"
                type="number"
                step="0.01"
                min="0"
                value={form.amount || ''}
                onChange={(e) => setForm({ ...form, amount: Number(e.target.value) })}
                required
              />
              <div className="grid grid-cols-2 gap-4">
                <Input
                  id="loan-lent-date"
                  label="Lent Date"
                  type="date"
                  value={form.lentDate}
                  onChange={(e) => setForm({ ...form, lentDate: e.target.value })}
                  required
                />
                <Input
                  id="loan-due-date"
                  label="Due Date"
                  type="date"
                  value={form.dueDate ?? ''}
                  onChange={(e) => setForm({ ...form, dueDate: e.target.value || null })}
                />
              </div>
              <Input
                id="loan-notes"
                label="Notes"
                value={form.notes ?? ''}
                onChange={(e) => setForm({ ...form, notes: e.target.value })}
                placeholder="Optional"
              />

              {formError && <p className="text-sm text-negative-600">{formError}</p>}

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setShowForm(false)}>
                  Cancel
                </Button>
                <Button type="submit" loading={saving}>
                  {editingId !== null ? 'Save Changes' : 'Create Loan'}
                </Button>
              </div>
            </form>
          </Card>
        </div>
      )}

      {repayLoan && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-primary-900/40 backdrop-blur-sm p-4">
          <Card className="w-full max-w-sm">
            <h2 className="mb-1 text-lg font-semibold text-primary-900">Record Repayment</h2>
            <p className="mb-4 text-sm text-primary-500">
              {repayLoan.borrower} · {money(repayLoan.outstanding)} outstanding
            </p>
            <form onSubmit={handleRepay} className="space-y-4">
              <Input
                id="repay-amount"
                label="Repayment Amount"
                type="number"
                step="0.01"
                min="0"
                max={repayLoan.outstanding}
                value={repayAmount || ''}
                onChange={(e) => setRepayAmount(Number(e.target.value))}
                required
                autoFocus
              />

              {repayError && <p className="text-sm text-negative-600">{repayError}</p>}

              <div className="flex justify-end gap-2 pt-2">
                <Button type="button" variant="secondary" onClick={() => setRepayLoan(null)}>
                  Cancel
                </Button>
                <Button type="submit" loading={repaying}>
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
