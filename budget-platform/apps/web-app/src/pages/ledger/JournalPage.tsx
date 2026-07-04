import { useEffect, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { EmptyState } from '@/components/ui/EmptyState'
import { ledgerService, JournalEntry, LedgerAccount } from '@/services/api/ledger.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}
const today = () => new Date().toISOString().slice(0, 10)

interface LineRow { accountId: number | ''; debit: string; credit: string }
const emptyLine = (): LineRow => ({ accountId: '', debit: '', credit: '' })

const sourceStyle: Record<string, string> = {
  MANUAL: 'bg-gold-100 text-gold-700',
  TRANSACTION: 'bg-primary-100 text-primary-600',
  OPENING: 'bg-positive-50 text-positive-700',
}

export function JournalPage() {
  const [entries, setEntries] = useState<JournalEntry[]>([])
  const [accounts, setAccounts] = useState<LedgerAccount[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [entryDate, setEntryDate] = useState(today())
  const [narration, setNarration] = useState('')
  const [lines, setLines] = useState<LineRow[]>([emptyLine(), emptyLine()])
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      const [e, a] = await Promise.all([ledgerService.journal(), ledgerService.accounts()])
      setEntries(e); setAccounts(a); setError('')
    } catch {
      setError('Failed to load the journal.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [])

  const totalDebit = lines.reduce((s, l) => s + (Number(l.debit) || 0), 0)
  const totalCredit = lines.reduce((s, l) => s + (Number(l.credit) || 0), 0)
  const balanced = totalDebit > 0 && Math.abs(totalDebit - totalCredit) < 0.005
  const validLines = lines.filter((l) => l.accountId !== '' && (Number(l.debit) > 0 || Number(l.credit) > 0))
  const canSave = balanced && validLines.length >= 2

  const setLine = (i: number, patch: Partial<LineRow>) =>
    setLines((prev) => prev.map((l, idx) => (idx === i ? { ...l, ...patch } : l)))

  const resetForm = () => {
    setEntryDate(today()); setNarration(''); setLines([emptyLine(), emptyLine()])
  }

  const save = async (e: FormEvent) => {
    e.preventDefault()
    if (!canSave) return
    setSaving(true)
    try {
      await ledgerService.createJournal(
        entryDate,
        narration.trim(),
        validLines.map((l) => ({
          accountId: Number(l.accountId),
          debit: Number(l.debit) || 0,
          credit: Number(l.credit) || 0,
        }))
      )
      resetForm(); setShowForm(false)
      await load()
    } catch {
      setError('Could not save the entry — make sure it is balanced.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Journal</h1>
          <p className="mt-1 text-sm text-primary-500">Every ledger entry. Add manual entries for adjustments, depreciation, accruals.</p>
        </div>
        <Button onClick={() => setShowForm((v) => !v)} disabled={accounts.length === 0}>
          {showForm ? 'Close' : 'New entry'}
        </Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>
      )}

      {showForm && (
        <Card className="animate-fade-up">
          <form onSubmit={save} className="space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Input id="j-date" label="Date" type="date" value={entryDate} onChange={(e) => setEntryDate(e.target.value)} required />
              <Input id="j-narration" label="Narration" placeholder="e.g. Monthly depreciation" value={narration} onChange={(e) => setNarration(e.target.value)} maxLength={500} />
            </div>

            <div className="space-y-2">
              <div className="grid grid-cols-12 gap-2 text-xs font-semibold uppercase tracking-wide text-primary-400">
                <span className="col-span-6">Account</span>
                <span className="col-span-3 text-right">Debit</span>
                <span className="col-span-3 text-right">Credit</span>
              </div>
              {lines.map((l, i) => (
                <div key={i} className="grid grid-cols-12 items-center gap-2">
                  <select
                    value={l.accountId}
                    onChange={(e) => setLine(i, { accountId: e.target.value ? Number(e.target.value) : '' })}
                    className="col-span-6 rounded-lg border border-white/70 bg-white/75 px-3 py-2 text-sm text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500"
                  >
                    <option value="">Select account…</option>
                    {accounts.map((a) => <option key={a.id} value={a.id}>{a.name} ({a.accountType})</option>)}
                  </select>
                  <input
                    type="number" step="0.01" min="0" placeholder="0.00"
                    value={l.debit}
                    onChange={(e) => setLine(i, { debit: e.target.value, credit: e.target.value ? '' : l.credit })}
                    className="col-span-3 rounded-lg border border-white/70 bg-white/75 px-3 py-2 text-right text-sm tabular-nums text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500"
                  />
                  <input
                    type="number" step="0.01" min="0" placeholder="0.00"
                    value={l.credit}
                    onChange={(e) => setLine(i, { credit: e.target.value, debit: e.target.value ? '' : l.debit })}
                    className="col-span-3 rounded-lg border border-white/70 bg-white/75 px-3 py-2 text-right text-sm tabular-nums text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500"
                  />
                </div>
              ))}
              <button type="button" onClick={() => setLines((p) => [...p, emptyLine()])} className="text-sm font-medium text-primary-600 hover:text-gold-600">
                + Add line
              </button>
            </div>

            <div className="flex items-center justify-between border-t border-primary-100 pt-3 text-sm">
              <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${balanced ? 'bg-positive-500 text-white' : 'bg-warning-500 text-white'}`}>
                {balanced ? 'Balanced' : 'Not balanced'}
              </span>
              <span className="tabular-nums text-primary-600">Dr {money(totalDebit)} &nbsp;·&nbsp; Cr {money(totalCredit)}</span>
            </div>

            <div className="flex justify-end gap-2">
              <Button type="button" variant="secondary" onClick={() => { resetForm(); setShowForm(false) }}>Cancel</Button>
              <Button type="submit" loading={saving} disabled={!canSave}>Post entry</Button>
            </div>
          </form>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : entries.length === 0 ? (
        <Card><EmptyState compact title="No journal entries" description="Transactions auto-post here; add manual entries for adjustments." /></Card>
      ) : (
        <div className="space-y-3">
          {entries.map((e) => (
            <Card key={e.id}>
              <div className="mb-2 flex items-center justify-between">
                <div className="flex items-center gap-2">
                  <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-semibold ${sourceStyle[e.sourceType] ?? 'bg-primary-100 text-primary-600'}`}>{e.sourceType}</span>
                  <span className="text-sm font-medium text-primary-900">{e.narration || '—'}</span>
                </div>
                <span className="text-xs text-primary-400">{e.entryDate}</span>
              </div>
              <table className="w-full text-sm">
                <tbody>
                  {e.lines.map((l, i) => (
                    <tr key={i}>
                      <td className="py-1 text-primary-600">{l.accountName}</td>
                      <td className="py-1 text-right tabular-nums text-primary-900">{l.debit > 0 ? money(l.debit) : ''}</td>
                      <td className="py-1 text-right tabular-nums text-primary-900">{l.credit > 0 ? money(l.credit) : ''}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </Card>
          ))}
        </div>
      )}
    </div>
  )
}
