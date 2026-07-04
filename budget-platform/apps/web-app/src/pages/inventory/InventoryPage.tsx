import { useEffect, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { EmptyState } from '@/components/ui/EmptyState'
import { inventoryService, InventorySummary } from '@/services/api/inventory.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}
function qtyFmt(value: number): string {
  return new Intl.NumberFormat(undefined, { maximumFractionDigits: 3 }).format(value)
}

export function InventoryPage() {
  const [data, setData] = useState<InventorySummary | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [name, setName] = useState('')
  const [sku, setSku] = useState('')
  const [unit, setUnit] = useState('PCS')
  const [quantity, setQuantity] = useState('')
  const [unitCost, setUnitCost] = useState('')
  const [saving, setSaving] = useState(false)

  // Per-row movement input
  const [moveId, setMoveId] = useState<number | null>(null)
  const [moveType, setMoveType] = useState<'IN' | 'OUT'>('IN')
  const [moveQty, setMoveQty] = useState('')
  const [moveCost, setMoveCost] = useState('')

  const load = async () => {
    setLoading(true)
    try { setData(await inventoryService.summary()); setError('') }
    catch { setError('Failed to load inventory.') }
    finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [])

  const add = async (e: FormEvent) => {
    e.preventDefault()
    if (!name.trim()) return
    setSaving(true)
    try {
      await inventoryService.create({
        name: name.trim(), sku: sku.trim() || null, unit: unit.trim() || 'PCS',
        quantity: Number(quantity) || 0, unitCost: Number(unitCost) || 0,
      })
      setName(''); setSku(''); setUnit('PCS'); setQuantity(''); setUnitCost(''); setShowForm(false); await load()
    } catch { setError('Could not add the item.') }
    finally { setSaving(false) }
  }

  const submitMove = async (id: number) => {
    const q = Number(moveQty)
    if (!q || q <= 0) return
    try {
      await inventoryService.move(id, moveType, q, Number(moveCost) || 0)
      setMoveId(null); setMoveQty(''); setMoveCost(''); await load()
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
      setError(msg ?? 'Stock movement failed.')
    }
  }

  const items = data?.items ?? []

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Inventory</h1>
          <p className="mt-1 text-sm text-primary-500">Stock register with weighted-average cost valuation.</p>
        </div>
        <Button onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close' : 'Add item'}</Button>
      </div>

      {error && <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>}

      {data && items.length > 0 && (
        <div className="grid grid-cols-2 gap-4">
          <Stat label="Stock items" value={String(data.itemCount)} />
          <Stat label="Total stock value" value={money(data.totalValue)} tone="text-positive-700" />
        </div>
      )}

      {showForm && (
        <Card className="animate-fade-up">
          <form onSubmit={add} className="grid grid-cols-1 gap-4 sm:grid-cols-3 lg:grid-cols-5">
            <Input id="i-name" label="Item name" value={name} onChange={(e) => setName(e.target.value)} maxLength={150} required />
            <Input id="i-sku" label="SKU / HSN" value={sku} onChange={(e) => setSku(e.target.value)} maxLength={60} />
            <Input id="i-unit" label="Unit" placeholder="PCS" value={unit} onChange={(e) => setUnit(e.target.value)} maxLength={20} />
            <Input id="i-qty" label="Opening qty" type="number" step="0.001" min="0" value={quantity} onChange={(e) => setQuantity(e.target.value)} />
            <Input id="i-cost" label="Unit cost" type="number" step="0.01" min="0" value={unitCost} onChange={(e) => setUnitCost(e.target.value)} />
            <div className="sm:col-span-3 lg:col-span-5 flex justify-end">
              <Button type="submit" loading={saving} disabled={!name.trim()}>Add item</Button>
            </div>
          </form>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : items.length === 0 ? (
        <Card><EmptyState compact title="No stock items" description="Add items to track quantity and valuation." /></Card>
      ) : (
        <Card padding={false}>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-primary-100 text-left text-xs uppercase tracking-wide text-primary-400">
                  <th className="px-4 py-3 font-semibold">Item</th>
                  <th className="px-4 py-3 font-semibold">SKU/HSN</th>
                  <th className="px-4 py-3 text-right font-semibold">Qty</th>
                  <th className="px-4 py-3 text-right font-semibold">Unit cost</th>
                  <th className="px-4 py-3 text-right font-semibold">Value</th>
                  <th className="px-4 py-3 text-right font-semibold">Movement</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-primary-100/70">
                {items.map((it) => (
                  <tr key={it.id} className="hover:bg-primary-50/40 align-top">
                    <td className="px-4 py-2.5 font-medium text-primary-900">{it.name}</td>
                    <td className="px-4 py-2.5 text-primary-500">{it.sku || '—'}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-primary-900">{qtyFmt(it.quantity)} {it.unit}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-primary-600">{money(it.unitCost)}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums font-semibold text-primary-900">{money(it.value)}</td>
                    <td className="px-4 py-2.5 text-right">
                      {moveId === it.id ? (
                        <div className="flex items-center justify-end gap-1.5">
                          <select value={moveType} onChange={(e) => setMoveType(e.target.value as 'IN' | 'OUT')}
                            className="rounded-lg border border-white/70 bg-white/75 px-2 py-1 text-xs shadow-soft focus:outline-none focus:ring-2 focus:ring-primary-500">
                            <option value="IN">In</option><option value="OUT">Out</option>
                          </select>
                          <input type="number" step="0.001" min="0" placeholder="Qty" value={moveQty} onChange={(e) => setMoveQty(e.target.value)}
                            className="w-16 rounded-lg border border-white/70 bg-white/75 px-2 py-1 text-right text-xs tabular-nums shadow-soft focus:outline-none focus:ring-2 focus:ring-primary-500" />
                          {moveType === 'IN' && (
                            <input type="number" step="0.01" min="0" placeholder="Cost" value={moveCost} onChange={(e) => setMoveCost(e.target.value)}
                              className="w-20 rounded-lg border border-white/70 bg-white/75 px-2 py-1 text-right text-xs tabular-nums shadow-soft focus:outline-none focus:ring-2 focus:ring-primary-500" />
                          )}
                          <Button size="sm" onClick={() => submitMove(it.id)}>Go</Button>
                          <button onClick={() => setMoveId(null)} className="text-xs text-primary-400 hover:text-primary-700">✕</button>
                        </div>
                      ) : (
                        <>
                          <button onClick={() => { setMoveId(it.id); setMoveType('IN'); setMoveQty(''); setMoveCost('') }} className="mr-3 text-xs font-medium text-primary-600 hover:underline">Stock in/out</button>
                          <button onClick={() => inventoryService.remove(it.id).then(load)} className="text-xs text-primary-400 hover:text-negative-600">Delete</button>
                        </>
                      )}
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
      <p className={`mt-1 text-2xl font-bold tabular-nums ${tone}`}>{value}</p>
    </Card>
  )
}
