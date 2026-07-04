import { useEffect, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { EmptyState } from '@/components/ui/EmptyState'
import { ledgerService, LedgerAccount, AccountType } from '@/services/api/ledger.service'

const TYPES: AccountType[] = ['ASSET', 'LIABILITY', 'EQUITY', 'INCOME', 'EXPENSE']

const typeStyle: Record<AccountType, string> = {
  ASSET: 'bg-positive-50 text-positive-700',
  LIABILITY: 'bg-negative-50 text-negative-600',
  EQUITY: 'bg-gold-100 text-gold-700',
  INCOME: 'bg-primary-100 text-primary-700',
  EXPENSE: 'bg-warning-50 text-warning-600',
}

export function ChartOfAccountsPage() {
  const [accounts, setAccounts] = useState<LedgerAccount[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [showForm, setShowForm] = useState(false)
  const [name, setName] = useState('')
  const [type, setType] = useState<AccountType>('EXPENSE')
  const [group, setGroup] = useState('')
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      setAccounts(await ledgerService.accounts())
      setError('')
    } catch {
      setError('Failed to load the chart of accounts.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [])

  const add = async (e: FormEvent) => {
    e.preventDefault()
    if (!name.trim()) return
    setSaving(true)
    try {
      await ledgerService.createAccount(name.trim(), type, group.trim() || undefined)
      setName(''); setGroup(''); setType('EXPENSE'); setShowForm(false)
      await load()
    } catch {
      setError('Could not create the account.')
    } finally {
      setSaving(false)
    }
  }

  const byType = (t: AccountType) => accounts.filter((a) => a.accountType === t)

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Chart of Accounts</h1>
          <p className="mt-1 text-sm text-primary-500">Every ledger account, grouped by type.</p>
        </div>
        <Button onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close' : 'Add account'}</Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>
      )}

      {showForm && (
        <Card className="animate-fade-up">
          <form onSubmit={add} className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <Input id="acc-name" label="Account name" value={name} onChange={(e) => setName(e.target.value)} maxLength={150} required />
            <div className="flex flex-col gap-1">
              <label htmlFor="acc-type" className="text-sm font-medium text-primary-700">Type</label>
              <select id="acc-type" value={type} onChange={(e) => setType(e.target.value as AccountType)}
                className="rounded-xl border border-white/70 bg-white/75 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500">
                {TYPES.map((t) => <option key={t} value={t}>{t}</option>)}
              </select>
            </div>
            <Input id="acc-group" label="Group (optional)" placeholder="e.g. Fixed Assets" value={group} onChange={(e) => setGroup(e.target.value)} maxLength={60} />
            <div className="sm:col-span-3 flex justify-end">
              <Button type="submit" loading={saving} disabled={!name.trim()}>Create account</Button>
            </div>
          </form>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : accounts.length === 0 ? (
        <Card><EmptyState compact title="No accounts yet" description="Accounts are created automatically from your wallets and categories." /></Card>
      ) : (
        <div className="space-y-4">
          {TYPES.filter((t) => byType(t).length > 0).map((t) => (
            <Card key={t}>
              <h2 className="mb-3 text-base font-semibold text-primary-800">
                {t.charAt(0) + t.slice(1).toLowerCase()}s
              </h2>
              <ul className="divide-y divide-primary-100/70">
                {byType(t).map((a) => (
                  <li key={a.id} className="flex items-center justify-between py-2.5">
                    <div className="flex items-center gap-3">
                      <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-semibold ${typeStyle[a.accountType]}`}>{a.accountType}</span>
                      <span className="text-sm font-medium text-primary-900">{a.name}</span>
                      {a.system && <span className="text-[10px] text-primary-400">system</span>}
                    </div>
                    <span className="text-xs text-primary-400">{a.groupName}</span>
                  </li>
                ))}
              </ul>
            </Card>
          ))}
        </div>
      )}
    </div>
  )
}
