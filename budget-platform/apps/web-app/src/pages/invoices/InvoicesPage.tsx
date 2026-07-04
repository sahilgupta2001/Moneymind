import { useEffect, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { EmptyState } from '@/components/ui/EmptyState'
import { invoiceService, Invoice } from '@/services/api/invoice.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}
const today = () => new Date().toISOString().slice(0, 10)

interface ItemRow { description: string; quantity: string; unitPrice: string; gstRate: string }
const emptyItem = (): ItemRow => ({ description: '', quantity: '1', unitPrice: '', gstRate: '18' })

export function InvoicesPage() {
  const [invoices, setInvoices] = useState<Invoice[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [customerName, setCustomerName] = useState('')
  const [invoiceDate, setInvoiceDate] = useState(today())
  const [dueDate, setDueDate] = useState('')
  const [items, setItems] = useState<ItemRow[]>([emptyItem()])
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try { setInvoices(await invoiceService.list()); setError('') }
    catch { setError('Failed to load invoices.') }
    finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [])

  const setItem = (i: number, patch: Partial<ItemRow>) =>
    setItems((prev) => prev.map((it, idx) => (idx === i ? { ...it, ...patch } : it)))

  const draftTotals = items.reduce((t, it) => {
    const sub = (Number(it.quantity) || 0) * (Number(it.unitPrice) || 0)
    const tax = sub * (Number(it.gstRate) || 0) / 100
    return { sub: t.sub + sub, tax: t.tax + tax }
  }, { sub: 0, tax: 0 })

  const resetForm = () => { setCustomerName(''); setInvoiceDate(today()); setDueDate(''); setItems([emptyItem()]) }

  const save = async (e: FormEvent) => {
    e.preventDefault()
    const valid = items.filter((it) => it.description.trim() && Number(it.unitPrice) >= 0)
    if (!customerName.trim() || valid.length === 0) return
    setSaving(true)
    try {
      await invoiceService.create({
        customerName: customerName.trim(), invoiceDate, dueDate: dueDate || null,
        items: valid.map((it) => ({
          description: it.description.trim(), quantity: Number(it.quantity) || 1,
          unitPrice: Number(it.unitPrice) || 0, gstRate: Number(it.gstRate) || 0,
        })),
      })
      resetForm(); setShowForm(false); await load()
    } catch { setError('Could not create the invoice.') }
    finally { setSaving(false) }
  }

  const outstanding = invoices.filter((i) => i.status === 'UNPAID').reduce((s, i) => s + i.total, 0)
  const overdue = invoices.filter((i) => i.overdue).reduce((s, i) => s + i.total, 0)

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Invoices</h1>
          <p className="mt-1 text-sm text-primary-500">Create GST invoices and track receivables.</p>
        </div>
        <Button onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close' : 'New invoice'}</Button>
      </div>

      {error && <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>}

      {invoices.length > 0 && (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
          <Stat label="Outstanding" value={money(outstanding)} tone="text-primary-900" />
          <Stat label="Overdue" value={money(overdue)} tone="text-negative-600" />
          <Stat label="Invoices" value={String(invoices.length)} tone="text-primary-900" />
        </div>
      )}

      {showForm && (
        <Card className="animate-fade-up">
          <form onSubmit={save} className="space-y-4">
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <Input id="inv-cust" label="Customer" value={customerName} onChange={(e) => setCustomerName(e.target.value)} maxLength={200} required />
              <Input id="inv-date" label="Invoice date" type="date" value={invoiceDate} onChange={(e) => setInvoiceDate(e.target.value)} required />
              <Input id="inv-due" label="Due date (optional)" type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
            </div>

            <div className="space-y-2">
              <div className="grid grid-cols-12 gap-2 text-xs font-semibold uppercase tracking-wide text-primary-400">
                <span className="col-span-5">Description</span>
                <span className="col-span-2 text-right">Qty</span>
                <span className="col-span-3 text-right">Unit price</span>
                <span className="col-span-2 text-right">GST %</span>
              </div>
              {items.map((it, i) => (
                <div key={i} className="grid grid-cols-12 gap-2">
                  <input className="col-span-5 rounded-lg border border-white/70 bg-white/75 px-3 py-2 text-sm shadow-soft focus:border-primary-400/60 focus:outline-none focus:ring-2 focus:ring-primary-500"
                    placeholder="Service / item" value={it.description} onChange={(e) => setItem(i, { description: e.target.value })} />
                  <input type="number" step="0.001" min="0" className="col-span-2 rounded-lg border border-white/70 bg-white/75 px-3 py-2 text-right text-sm tabular-nums shadow-soft focus:outline-none focus:ring-2 focus:ring-primary-500"
                    value={it.quantity} onChange={(e) => setItem(i, { quantity: e.target.value })} />
                  <input type="number" step="0.01" min="0" className="col-span-3 rounded-lg border border-white/70 bg-white/75 px-3 py-2 text-right text-sm tabular-nums shadow-soft focus:outline-none focus:ring-2 focus:ring-primary-500"
                    placeholder="0.00" value={it.unitPrice} onChange={(e) => setItem(i, { unitPrice: e.target.value })} />
                  <input type="number" step="0.01" min="0" max="100" className="col-span-2 rounded-lg border border-white/70 bg-white/75 px-3 py-2 text-right text-sm tabular-nums shadow-soft focus:outline-none focus:ring-2 focus:ring-primary-500"
                    value={it.gstRate} onChange={(e) => setItem(i, { gstRate: e.target.value })} />
                </div>
              ))}
              <button type="button" onClick={() => setItems((p) => [...p, emptyItem()])} className="text-sm font-medium text-primary-600 hover:text-gold-600">+ Add line</button>
            </div>

            <div className="flex items-center justify-end gap-6 border-t border-primary-100 pt-3 text-sm tabular-nums">
              <span className="text-primary-500">Subtotal {money(draftTotals.sub)}</span>
              <span className="text-primary-500">GST {money(draftTotals.tax)}</span>
              <span className="font-bold text-primary-900">Total {money(draftTotals.sub + draftTotals.tax)}</span>
            </div>

            <div className="flex justify-end gap-2">
              <Button type="button" variant="secondary" onClick={() => { resetForm(); setShowForm(false) }}>Cancel</Button>
              <Button type="submit" loading={saving} disabled={!customerName.trim()}>Create invoice</Button>
            </div>
          </form>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : invoices.length === 0 ? (
        <Card><EmptyState compact title="No invoices yet" description="Create your first GST invoice to start tracking receivables." /></Card>
      ) : (
        <Card padding={false}>
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-primary-100 text-left text-xs uppercase tracking-wide text-primary-400">
                <th className="px-5 py-3 font-semibold">Invoice</th>
                <th className="px-5 py-3 font-semibold">Customer</th>
                <th className="px-5 py-3 font-semibold">Date</th>
                <th className="px-5 py-3 font-semibold">Status</th>
                <th className="px-5 py-3 text-right font-semibold">Total</th>
                <th className="px-5 py-3"></th>
              </tr>
            </thead>
            <tbody className="divide-y divide-primary-100/70">
              {invoices.map((inv) => (
                <tr key={inv.id} className="hover:bg-primary-50/40">
                  <td className="px-5 py-2.5 font-medium text-primary-900">{inv.invoiceNumber}</td>
                  <td className="px-5 py-2.5 text-primary-600">{inv.customerName}</td>
                  <td className="px-5 py-2.5 text-primary-500">{inv.invoiceDate}</td>
                  <td className="px-5 py-2.5">
                    <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-semibold ${
                      inv.status === 'PAID' ? 'bg-positive-50 text-positive-700'
                        : inv.overdue ? 'bg-negative-50 text-negative-600' : 'bg-warning-50 text-warning-600'}`}>
                      {inv.status === 'PAID' ? 'PAID' : inv.overdue ? 'OVERDUE' : 'UNPAID'}
                    </span>
                  </td>
                  <td className="px-5 py-2.5 text-right tabular-nums font-medium text-primary-900">{money(inv.total)}</td>
                  <td className="px-5 py-2.5 text-right">
                    {inv.status === 'UNPAID' && (
                      <button onClick={() => invoiceService.setPaid(inv.id, true).then(load)} className="mr-3 text-xs font-medium text-positive-600 hover:underline">Mark paid</button>
                    )}
                    <button onClick={() => invoiceService.remove(inv.id).then(load)} className="text-xs text-primary-400 hover:text-negative-600">Delete</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
      )}
    </div>
  )
}

function Stat({ label, value, tone }: { label: string; value: string; tone: string }) {
  return (
    <Card>
      <p className="text-xs font-medium text-primary-500">{label}</p>
      <p className={`mt-1 text-2xl font-bold tabular-nums ${tone}`}>{value}</p>
    </Card>
  )
}
