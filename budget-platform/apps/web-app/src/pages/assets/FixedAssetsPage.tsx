import { useEffect, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { EmptyState } from '@/components/ui/EmptyState'
import { assetService, FixedAsset } from '@/services/api/asset.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}
const today = () => new Date().toISOString().slice(0, 10)

export function FixedAssetsPage() {
  const [assets, setAssets] = useState<FixedAsset[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [name, setName] = useState('')
  const [cost, setCost] = useState('')
  const [purchaseDate, setPurchaseDate] = useState(today())
  const [life, setLife] = useState('5')
  const [salvage, setSalvage] = useState('')
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try { setAssets(await assetService.list()); setError('') }
    catch { setError('Failed to load fixed assets.') }
    finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [])

  const add = async (e: FormEvent) => {
    e.preventDefault()
    if (!name.trim() || !cost) return
    setSaving(true)
    try {
      await assetService.create({
        name: name.trim(), cost: Number(cost), purchaseDate,
        usefulLifeYears: Number(life) || 1, salvageValue: salvage ? Number(salvage) : 0,
      })
      setName(''); setCost(''); setLife('5'); setSalvage(''); setPurchaseDate(today()); setShowForm(false)
      await load()
    } catch { setError('Could not add the asset.') }
    finally { setSaving(false) }
  }

  const remove = async (id: number) => {
    try { await assetService.remove(id); await load() } catch { setError('Could not delete the asset.') }
  }

  const totals = assets.reduce((t, a) => ({
    cost: t.cost + a.cost, acc: t.acc + a.accumulatedDepreciation, wdv: t.wdv + a.bookValue,
  }), { cost: 0, acc: 0, wdv: 0 })

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Fixed Assets</h1>
          <p className="mt-1 text-sm text-primary-500">Asset register with straight-line depreciation and written-down value.</p>
        </div>
        <Button onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close' : 'Add asset'}</Button>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>
      )}

      {showForm && (
        <Card className="animate-fade-up">
          <form onSubmit={add} className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-5">
            <Input id="a-name" label="Asset name" value={name} onChange={(e) => setName(e.target.value)} maxLength={150} required />
            <Input id="a-cost" label="Cost" type="number" step="0.01" min="0" value={cost} onChange={(e) => setCost(e.target.value)} required />
            <Input id="a-date" label="Purchase date" type="date" value={purchaseDate} onChange={(e) => setPurchaseDate(e.target.value)} required />
            <Input id="a-life" label="Useful life (yrs)" type="number" min="1" value={life} onChange={(e) => setLife(e.target.value)} required />
            <Input id="a-salvage" label="Salvage value" type="number" step="0.01" min="0" placeholder="0" value={salvage} onChange={(e) => setSalvage(e.target.value)} />
            <div className="sm:col-span-2 lg:col-span-5 flex justify-end">
              <Button type="submit" loading={saving} disabled={!name.trim() || !cost}>Add asset</Button>
            </div>
          </form>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : assets.length === 0 ? (
        <Card><EmptyState compact title="No assets yet" description="Add equipment, vehicles, or other capital assets to track depreciation." /></Card>
      ) : (
        <Card padding={false}>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-primary-100 text-left text-xs uppercase tracking-wide text-primary-400">
                  <th className="px-5 py-3 font-semibold">Asset</th>
                  <th className="px-5 py-3 font-semibold">Purchased</th>
                  <th className="px-5 py-3 font-semibold">Life</th>
                  <th className="px-5 py-3 text-right font-semibold">Cost</th>
                  <th className="px-5 py-3 text-right font-semibold">Annual dep.</th>
                  <th className="px-5 py-3 text-right font-semibold">Accum. dep.</th>
                  <th className="px-5 py-3 text-right font-semibold">Book value</th>
                  <th className="px-5 py-3"></th>
                </tr>
              </thead>
              <tbody className="divide-y divide-primary-100/70">
                {assets.map((a) => (
                  <tr key={a.id} className="hover:bg-primary-50/40">
                    <td className="px-5 py-2.5 font-medium text-primary-900">{a.name}</td>
                    <td className="px-5 py-2.5 text-primary-500">{a.purchaseDate}</td>
                    <td className="px-5 py-2.5 text-primary-500">{a.usefulLifeYears}y</td>
                    <td className="px-5 py-2.5 text-right tabular-nums text-primary-900">{money(a.cost)}</td>
                    <td className="px-5 py-2.5 text-right tabular-nums text-primary-600">{money(a.annualDepreciation)}</td>
                    <td className="px-5 py-2.5 text-right tabular-nums text-negative-600">{money(a.accumulatedDepreciation)}</td>
                    <td className="px-5 py-2.5 text-right tabular-nums font-semibold text-primary-900">{money(a.bookValue)}</td>
                    <td className="px-5 py-2.5 text-right">
                      <button onClick={() => remove(a.id)} className="text-xs text-primary-400 hover:text-negative-600">Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
              <tfoot>
                <tr className="border-t-2 border-primary-200 font-semibold text-primary-900">
                  <td className="px-5 py-3" colSpan={3}>Total</td>
                  <td className="px-5 py-3 text-right tabular-nums">{money(totals.cost)}</td>
                  <td className="px-5 py-3"></td>
                  <td className="px-5 py-3 text-right tabular-nums text-negative-600">{money(totals.acc)}</td>
                  <td className="px-5 py-3 text-right tabular-nums">{money(totals.wdv)}</td>
                  <td className="px-5 py-3"></td>
                </tr>
              </tfoot>
            </table>
          </div>
        </Card>
      )}
    </div>
  )
}
