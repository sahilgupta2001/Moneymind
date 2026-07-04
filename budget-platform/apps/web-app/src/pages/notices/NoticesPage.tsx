import { useEffect, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { EmptyState } from '@/components/ui/EmptyState'
import { noticeService, Notice, NoticeCategory, NoticeStatus, NoticeSummary } from '@/services/api/notice.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}
const today = () => new Date().toISOString().slice(0, 10)

const CATEGORIES: { value: NoticeCategory; label: string }[] = [
  { value: 'INCOME_TAX', label: 'Income Tax' },
  { value: 'GST', label: 'GST' },
  { value: 'ROC', label: 'ROC / MCA' },
  { value: 'OTHER', label: 'Other' },
]
const STATUSES: NoticeStatus[] = ['OPEN', 'RESPONDED', 'CLOSED']

const catStyle: Record<NoticeCategory, string> = {
  INCOME_TAX: 'bg-positive-50 text-positive-700',
  GST: 'bg-primary-100 text-primary-700',
  ROC: 'bg-negative-50 text-negative-600',
  OTHER: 'bg-primary-100/60 text-primary-500',
}
const statusStyle: Record<NoticeStatus, string> = {
  OPEN: 'bg-warning-50 text-warning-600',
  RESPONDED: 'bg-primary-100 text-primary-700',
  CLOSED: 'bg-positive-50 text-positive-700',
}

export function NoticesPage() {
  const [data, setData] = useState<NoticeSummary | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [title, setTitle] = useState('')
  const [category, setCategory] = useState<NoticeCategory>('INCOME_TAX')
  const [reference, setReference] = useState('')
  const [authority, setAuthority] = useState('')
  const [receivedDate, setReceivedDate] = useState(today())
  const [dueDate, setDueDate] = useState('')
  const [amount, setAmount] = useState('')
  const [notes, setNotes] = useState('')
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try { setData(await noticeService.summary()); setError('') }
    catch { setError('Failed to load notices.') }
    finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [])

  const add = async (e: FormEvent) => {
    e.preventDefault()
    if (!title.trim()) return
    setSaving(true)
    try {
      await noticeService.create({
        title: title.trim(), category, referenceNumber: reference.trim() || null,
        authority: authority.trim() || null, receivedDate: receivedDate || null,
        dueDate: dueDate || null, amount: amount ? Number(amount) : null, notes: notes.trim() || null,
      })
      setTitle(''); setReference(''); setAuthority(''); setReceivedDate(today()); setDueDate(''); setAmount(''); setNotes('')
      setCategory('INCOME_TAX'); setShowForm(false); await load()
    } catch { setError('Could not add the notice.') }
    finally { setSaving(false) }
  }

  const notices: Notice[] = data?.notices ?? []

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Notices &amp; Litigation</h1>
          <p className="mt-1 text-sm text-primary-500">Track tax notices and response deadlines (Income Tax, GST, ROC).</p>
        </div>
        <Button onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close' : 'Add notice'}</Button>
      </div>

      {error && <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>}

      {data && notices.length > 0 && (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
          <Stat label="Open" value={String(data.openCount)} />
          <Stat label="Overdue" value={String(data.overdueCount)} tone="text-negative-600" />
          <Stat label="Total notices" value={String(notices.length)} />
        </div>
      )}

      {showForm && (
        <Card className="animate-fade-up">
          <form onSubmit={add} className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Input id="n-title" label="Title" placeholder="e.g. Notice u/s 143(2)" value={title} onChange={(e) => setTitle(e.target.value)} maxLength={200} required />
            <div className="flex flex-col gap-1">
              <label htmlFor="n-cat" className="text-sm font-medium text-primary-700">Category</label>
              <select id="n-cat" value={category} onChange={(e) => setCategory(e.target.value as NoticeCategory)}
                className="rounded-xl border border-white/70 bg-white/75 px-3.5 py-2.5 text-sm text-primary-900 shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500">
                {CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
              </select>
            </div>
            <Input id="n-ref" label="Reference no." value={reference} onChange={(e) => setReference(e.target.value)} maxLength={80} />
            <Input id="n-auth" label="Authority" placeholder="e.g. ITO Ward 1(2)" value={authority} onChange={(e) => setAuthority(e.target.value)} maxLength={150} />
            <Input id="n-recv" label="Received date" type="date" value={receivedDate} onChange={(e) => setReceivedDate(e.target.value)} />
            <Input id="n-due" label="Response due date" type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
            <Input id="n-amt" label="Amount involved (optional)" type="number" step="0.01" min="0" value={amount} onChange={(e) => setAmount(e.target.value)} />
            <Input id="n-notes" label="Notes" value={notes} onChange={(e) => setNotes(e.target.value)} maxLength={1000} />
            <div className="sm:col-span-2 flex justify-end">
              <Button type="submit" loading={saving} disabled={!title.trim()}>Add notice</Button>
            </div>
          </form>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : notices.length === 0 ? (
        <Card><EmptyState compact title="No notices" description="Log tax notices to track their response deadlines." /></Card>
      ) : (
        <div className="space-y-3">
          {notices.map((n) => (
            <Card key={n.id} className={n.overdue ? 'border-negative-400/40' : ''}>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-semibold ${catStyle[n.category]}`}>
                      {CATEGORIES.find((c) => c.value === n.category)?.label}
                    </span>
                    <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-semibold ${statusStyle[n.status]}`}>{n.status}</span>
                    {n.overdue && <span className="inline-flex items-center rounded-full bg-negative-500 px-2 py-0.5 text-[10px] font-bold text-white">OVERDUE</span>}
                  </div>
                  <p className="mt-1.5 text-sm font-semibold text-primary-900">{n.title}</p>
                  <p className="text-xs text-primary-400">
                    {n.authority}{n.referenceNumber ? ` · ${n.referenceNumber}` : ''}
                    {n.dueDate ? ` · due ${n.dueDate}` : ''}
                    {n.amount != null ? ` · ₹${money(n.amount)}` : ''}
                  </p>
                  {n.notes && <p className="mt-1 text-xs text-primary-500">{n.notes}</p>}
                </div>
                <div className="flex items-center gap-2">
                  <select value={n.status} onChange={(e) => noticeService.setStatus(n.id, e.target.value as NoticeStatus).then(load)}
                    className="rounded-lg border border-white/70 bg-white/75 px-2 py-1 text-xs text-primary-700 shadow-soft focus:outline-none focus:ring-2 focus:ring-primary-500">
                    {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
                  </select>
                  <button onClick={() => noticeService.remove(n.id).then(load)} className="text-xs text-primary-400 hover:text-negative-600">Delete</button>
                </div>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  )
}

function Stat({ label, value, tone = 'text-primary-900' }: { label: string; value: string; tone?: string }) {
  return (
    <Card>
      <p className="text-xs font-medium text-primary-500">{label}</p>
      <p className={`mt-1 text-2xl font-bold tabular-nums ${tone}`}>{value}</p>
    </Card>
  )
}
