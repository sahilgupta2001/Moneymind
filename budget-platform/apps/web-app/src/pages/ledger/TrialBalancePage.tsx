import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { EmptyState } from '@/components/ui/EmptyState'
import { ledgerService, TrialBalance } from '@/services/api/ledger.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

export function TrialBalancePage() {
  const [tb, setTb] = useState<TrialBalance | null>(null)
  const [loading, setLoading] = useState(true)
  const [rebuilding, setRebuilding] = useState(false)
  const [error, setError] = useState('')

  const load = async () => {
    setLoading(true)
    try {
      setTb(await ledgerService.trialBalance())
      setError('')
    } catch {
      setError('Failed to load the trial balance.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [])

  const rebuild = async () => {
    setRebuilding(true)
    try {
      await ledgerService.backfill()
      await load()
    } catch {
      setError('Rebuild failed.')
    } finally {
      setRebuilding(false)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Trial Balance</h1>
          <p className="mt-1 text-sm text-primary-500">
            Every account's balance from the double-entry ledger {tb && `(as of ${tb.asOf}, ${tb.baseCurrency})`}.
          </p>
        </div>
        <Button variant="secondary" onClick={rebuild} loading={rebuilding}>Rebuild ledger</Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : !tb || tb.rows.length === 0 ? (
        <Card>
          <EmptyState
            compact
            title="Ledger is empty"
            description="Add transactions, or click Rebuild ledger to post existing data into the books."
          />
        </Card>
      ) : (
        <Card padding={false}>
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-primary-100 text-left text-xs uppercase tracking-wide text-primary-400">
                <th className="px-5 py-3 font-semibold">Account</th>
                <th className="px-5 py-3 font-semibold">Type</th>
                <th className="px-5 py-3 text-right font-semibold">Debit</th>
                <th className="px-5 py-3 text-right font-semibold">Credit</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-primary-100/70">
              {tb.rows.map((r) => (
                <tr key={r.accountId} className="hover:bg-primary-50/40">
                  <td className="px-5 py-2.5 font-medium text-primary-900">{r.name}</td>
                  <td className="px-5 py-2.5 text-xs text-primary-400">{r.accountType}</td>
                  <td className="px-5 py-2.5 text-right tabular-nums text-primary-900">{r.debit > 0 ? money(r.debit) : ''}</td>
                  <td className="px-5 py-2.5 text-right tabular-nums text-primary-900">{r.credit > 0 ? money(r.credit) : ''}</td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr className="border-t-2 border-primary-200 font-semibold text-primary-900">
                <td className="px-5 py-3" colSpan={2}>
                  Total{' '}
                  <span className={`ml-2 rounded-full px-2 py-0.5 text-[10px] font-bold ${tb.balanced ? 'bg-positive-500 text-white' : 'bg-negative-500 text-white'}`}>
                    {tb.balanced ? 'BALANCED' : 'OUT OF BALANCE'}
                  </span>
                </td>
                <td className="px-5 py-3 text-right tabular-nums">{money(tb.totalDebit)}</td>
                <td className="px-5 py-3 text-right tabular-nums">{money(tb.totalCredit)}</td>
              </tr>
            </tfoot>
          </table>
        </Card>
      )}
    </div>
  )
}
