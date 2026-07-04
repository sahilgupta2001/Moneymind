import { useEffect, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { EmptyState } from '@/components/ui/EmptyState'
import { gst2bService, Gst2bSummary } from '@/services/api/gst2b.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

export function Gst2bPage() {
  const [data, setData] = useState<Gst2bSummary | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [supplierName, setSupplierName] = useState('')
  const [gstin, setGstin] = useState('')
  const [invoiceNumber, setInvoiceNumber] = useState('')
  const [invoiceDate, setInvoiceDate] = useState('')
  const [taxableValue, setTaxableValue] = useState('')
  const [gstAmount, setGstAmount] = useState('')
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try { setData(await gst2bService.summary()); setError('') }
    catch { setError('Failed to load GSTR-2B.') }
    finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [])

  const add = async (e: FormEvent) => {
    e.preventDefault()
    if (!supplierName.trim()) return
    setSaving(true)
    try {
      await gst2bService.create({
        supplierName: supplierName.trim(), gstin: gstin.trim() || undefined,
        invoiceNumber: invoiceNumber.trim() || undefined, invoiceDate: invoiceDate || null,
        taxableValue: Number(taxableValue) || 0, gstAmount: Number(gstAmount) || 0,
      })
      setSupplierName(''); setGstin(''); setInvoiceNumber(''); setInvoiceDate(''); setTaxableValue(''); setGstAmount(''); setShowForm(false)
      await load()
    } catch { setError('Could not add the entry.') }
    finally { setSaving(false) }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">GSTR-2B Reconciliation</h1>
          <p className="mt-1 text-sm text-primary-500">Track input tax credit from your 2B and tick off what's matched in your books.</p>
        </div>
        <Button onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close' : 'Add 2B entry'}</Button>
      </div>

      {error && <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>}

      {data && data.entries.length > 0 && (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3">
          <Stat label="Total ITC (2B)" value={money(data.totalItc)} />
          <Stat label="Matched ITC" value={money(data.matchedItc)} tone="text-positive-700" />
          <Stat label={`Pending (${data.pendingCount})`} value={money(data.pendingItc)} tone="text-warning-600" />
        </div>
      )}

      {showForm && (
        <Card className="animate-fade-up">
          <form onSubmit={add} className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <Input id="g-sup" label="Supplier" value={supplierName} onChange={(e) => setSupplierName(e.target.value)} maxLength={200} required />
            <Input id="g-gstin" label="GSTIN" value={gstin} onChange={(e) => setGstin(e.target.value)} maxLength={20} />
            <Input id="g-inv" label="Invoice no." value={invoiceNumber} onChange={(e) => setInvoiceNumber(e.target.value)} maxLength={40} />
            <Input id="g-date" label="Invoice date" type="date" value={invoiceDate} onChange={(e) => setInvoiceDate(e.target.value)} />
            <Input id="g-tax" label="Taxable value" type="number" step="0.01" min="0" value={taxableValue} onChange={(e) => setTaxableValue(e.target.value)} />
            <Input id="g-gst" label="GST (ITC)" type="number" step="0.01" min="0" value={gstAmount} onChange={(e) => setGstAmount(e.target.value)} />
            <div className="sm:col-span-3 flex justify-end">
              <Button type="submit" loading={saving} disabled={!supplierName.trim()}>Add entry</Button>
            </div>
          </form>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : !data || data.entries.length === 0 ? (
        <Card><EmptyState compact title="No 2B entries" description="Add the purchases from your GSTR-2B to start reconciling input tax credit." /></Card>
      ) : (
        <Card padding={false}>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-primary-100 text-left text-xs uppercase tracking-wide text-primary-400">
                  <th className="px-4 py-3 font-semibold">Matched</th>
                  <th className="px-4 py-3 font-semibold">Supplier</th>
                  <th className="px-4 py-3 font-semibold">Invoice</th>
                  <th className="px-4 py-3 text-right font-semibold">Taxable</th>
                  <th className="px-4 py-3 text-right font-semibold">ITC</th>
                  <th className="px-4 py-3"></th>
                </tr>
              </thead>
              <tbody className="divide-y divide-primary-100/70">
                {data.entries.map((e) => (
                  <tr key={e.id} className={e.matched ? 'bg-positive-50/30' : 'hover:bg-primary-50/40'}>
                    <td className="px-4 py-2.5">
                      <input type="checkbox" checked={e.matched}
                        onChange={(ev) => gst2bService.setMatched(e.id, ev.target.checked).then(load)}
                        className="h-4 w-4 rounded border-primary-300 text-primary-600 focus:ring-primary-500" />
                    </td>
                    <td className="px-4 py-2.5">
                      <p className="font-medium text-primary-900">{e.supplierName}</p>
                      {e.gstin && <p className="text-xs text-primary-400">{e.gstin}</p>}
                    </td>
                    <td className="px-4 py-2.5 text-primary-500">{e.invoiceNumber || '—'}{e.invoiceDate ? ` · ${e.invoiceDate}` : ''}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-primary-600">{money(e.taxableValue)}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums font-medium text-primary-900">{money(e.gstAmount)}</td>
                    <td className="px-4 py-2.5 text-right">
                      <button onClick={() => gst2bService.remove(e.id).then(load)} className="text-xs text-primary-400 hover:text-negative-600">Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}
    </div>
  )
}

function Stat({ label, value, tone = 'text-primary-900' }: { label: string; value: string; tone?: string }) {
  return (
    <Card>
      <p className="text-xs font-medium text-primary-500">{label}</p>
      <p className={`mt-1 text-xl font-bold tabular-nums ${tone}`}>{value}</p>
    </Card>
  )
}
