import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { walletService, Wallet } from '@/services/api/wallet.service'
import { reconciliationService, Reconciliation } from '@/services/api/reconciliation.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

export function BankReconciliationPage() {
  const [wallets, setWallets] = useState<Wallet[]>([])
  const [walletId, setWalletId] = useState<number | ''>('')
  const [recon, setRecon] = useState<Reconciliation | null>(null)
  const [statementBalance, setStatementBalance] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    walletService.list()
      .then((w) => {
        const active = w.filter((x) => !x.archived)
        setWallets(active)
        if (active.length && walletId === '') setWalletId(active[0].id)
      })
      .catch(() => setError('Failed to load wallets.'))
      .finally(() => setLoading(false))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const loadRecon = async (id: number) => {
    try { setRecon(await reconciliationService.forWallet(id)); setError('') }
    catch { setError('Failed to load reconciliation.') }
  }

  useEffect(() => { if (walletId !== '') void loadRecon(Number(walletId)) }, [walletId])

  const toggle = async (transactionId: number, reconciled: boolean) => {
    await reconciliationService.setReconciled(transactionId, reconciled)
    if (walletId !== '') await loadRecon(Number(walletId))
  }

  const stmt = statementBalance === '' ? null : Number(statementBalance)
  const difference = recon && stmt != null ? stmt - recon.clearedBalance : null
  const matched = difference != null && Math.abs(difference) < 0.005

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">Bank Reconciliation</h1>
        <p className="mt-1 text-sm text-primary-500">Tick off transactions that have cleared, then match the cleared balance to your bank statement.</p>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : wallets.length === 0 ? (
        <Card><EmptyState compact title="No wallets" description="Create a wallet to reconcile it against a bank statement." /></Card>
      ) : (
        <>
          <Card>
            <div className="flex flex-wrap items-end gap-4">
              <div className="flex flex-col gap-1">
                <label htmlFor="rec-wallet" className="text-sm font-medium text-primary-700">Wallet</label>
                <select id="rec-wallet" value={walletId} onChange={(e) => setWalletId(Number(e.target.value))}
                  className="rounded-xl border border-white/70 bg-white/75 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500">
                  {wallets.map((w) => <option key={w.id} value={w.id}>{w.name} ({w.currency})</option>)}
                </select>
              </div>
              <div className="flex flex-col gap-1">
                <label htmlFor="rec-stmt" className="text-sm font-medium text-primary-700">Statement closing balance</label>
                <input id="rec-stmt" type="number" step="0.01" placeholder="0.00" value={statementBalance}
                  onChange={(e) => setStatementBalance(e.target.value)}
                  className="rounded-xl border border-white/70 bg-white/75 px-3.5 py-2.5 text-sm tabular-nums text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500" />
              </div>
            </div>

            {recon && (
              <div className="mt-4 grid grid-cols-2 gap-4 sm:grid-cols-4">
                <Stat label="Book balance" value={`${recon.currency} ${money(recon.bookBalance)}`} />
                <Stat label="Cleared balance" value={`${recon.currency} ${money(recon.clearedBalance)}`} />
                <Stat label="Unreconciled" value={String(recon.unreconciledCount)} />
                {difference != null && (
                  <div className={`rounded-xl px-3 py-2 ${matched ? 'bg-positive-50' : 'bg-warning-50'}`}>
                    <p className="text-xs font-medium text-primary-500">Difference</p>
                    <p className={`text-lg font-bold tabular-nums ${matched ? 'text-positive-700' : 'text-warning-600'}`}>
                      {matched ? 'Matched ✓' : `${recon.currency} ${money(difference)}`}
                    </p>
                  </div>
                )}
              </div>
            )}
          </Card>

          {recon && (
            recon.lines.length === 0 ? (
              <Card><EmptyState compact title="No transactions" description="This wallet has no transactions to reconcile." /></Card>
            ) : (
              <Card padding={false}>
                <table className="w-full text-sm">
                  <thead>
                    <tr className="border-b border-primary-100 text-left text-xs uppercase tracking-wide text-primary-400">
                      <th className="px-5 py-3 font-semibold">Cleared</th>
                      <th className="px-5 py-3 font-semibold">Date</th>
                      <th className="px-5 py-3 font-semibold">Description</th>
                      <th className="px-5 py-3 text-right font-semibold">Amount</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-primary-100/70">
                    {recon.lines.map((l) => (
                      <tr key={l.transactionId} className={l.reconciled ? 'bg-positive-50/30' : 'hover:bg-primary-50/40'}>
                        <td className="px-5 py-2.5">
                          <input type="checkbox" checked={l.reconciled}
                            onChange={(e) => toggle(l.transactionId, e.target.checked)}
                            className="h-4 w-4 rounded border-primary-300 text-primary-600 focus:ring-primary-500" />
                        </td>
                        <td className="px-5 py-2.5 text-primary-500">{l.occurredOn}</td>
                        <td className="px-5 py-2.5 font-medium text-primary-900">{l.description}</td>
                        <td className={`px-5 py-2.5 text-right tabular-nums ${l.effect < 0 ? 'text-negative-600' : 'text-positive-600'}`}>
                          {l.effect < 0 ? '−' : '+'}{money(Math.abs(l.effect))}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </Card>
            )
          )}
        </>
      )}
    </div>
  )
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl bg-primary-50/60 px-3 py-2">
      <p className="text-xs font-medium text-primary-500">{label}</p>
      <p className="text-lg font-bold tabular-nums text-primary-900">{value}</p>
    </div>
  )
}
