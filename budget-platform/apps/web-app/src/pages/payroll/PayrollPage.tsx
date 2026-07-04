import { useEffect, useState, FormEvent } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import { Input } from '@/components/ui/Input'
import { EmptyState } from '@/components/ui/EmptyState'
import { payrollService, PayrollRegister } from '@/services/api/payroll.service'

function money(value: number): string {
  return new Intl.NumberFormat(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(value)
}

export function PayrollPage() {
  const [reg, setReg] = useState<PayrollRegister | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [name, setName] = useState('')
  const [basic, setBasic] = useState('')
  const [hra, setHra] = useState('')
  const [allowances, setAllowances] = useState('')
  const [tds, setTds] = useState('')
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try { setReg(await payrollService.register()); setError('') }
    catch { setError('Failed to load payroll.') }
    finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [])

  const add = async (e: FormEvent) => {
    e.preventDefault()
    if (!name.trim()) return
    setSaving(true)
    try {
      await payrollService.create({
        name: name.trim(), basicSalary: Number(basic) || 0, hra: Number(hra) || 0,
        allowances: Number(allowances) || 0, monthlyTds: Number(tds) || 0,
      })
      setName(''); setBasic(''); setHra(''); setAllowances(''); setTds(''); setShowForm(false)
      await load()
    } catch { setError('Could not add the employee.') }
    finally { setSaving(false) }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Payroll</h1>
          <p className="mt-1 text-sm text-primary-500">Monthly payroll register with PF, ESI, professional tax and TDS.</p>
        </div>
        <Button onClick={() => setShowForm((v) => !v)}>{showForm ? 'Close' : 'Add employee'}</Button>
      </div>

      {error && <Card className="border-negative-500/30 bg-negative-50/80"><p className="text-sm text-negative-700">{error}</p></Card>}

      {reg && reg.payslips.length > 0 && (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
          <Stat label="Gross payroll" value={money(reg.totalGross)} />
          <Stat label="Deductions" value={money(reg.totalDeductions)} tone="text-negative-600" />
          <Stat label="Net payable" value={money(reg.totalNet)} tone="text-positive-700" />
          <Stat label="Total CTC" value={money(reg.totalCtc)} />
        </div>
      )}

      {showForm && (
        <Card className="animate-fade-up">
          <form onSubmit={add} className="grid grid-cols-1 gap-4 sm:grid-cols-3 lg:grid-cols-5">
            <Input id="e-name" label="Employee" value={name} onChange={(e) => setName(e.target.value)} maxLength={150} required />
            <Input id="e-basic" label="Basic" type="number" step="0.01" min="0" value={basic} onChange={(e) => setBasic(e.target.value)} />
            <Input id="e-hra" label="HRA" type="number" step="0.01" min="0" value={hra} onChange={(e) => setHra(e.target.value)} />
            <Input id="e-allow" label="Allowances" type="number" step="0.01" min="0" value={allowances} onChange={(e) => setAllowances(e.target.value)} />
            <Input id="e-tds" label="Monthly TDS" type="number" step="0.01" min="0" value={tds} onChange={(e) => setTds(e.target.value)} />
            <div className="sm:col-span-3 lg:col-span-5 flex justify-end">
              <Button type="submit" loading={saving} disabled={!name.trim()}>Add employee</Button>
            </div>
          </form>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : !reg || reg.payslips.length === 0 ? (
        <Card><EmptyState compact title="No employees yet" description="Add employees to generate the monthly payroll register." /></Card>
      ) : (
        <Card padding={false}>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-primary-100 text-left text-xs uppercase tracking-wide text-primary-400">
                  <th className="px-4 py-3 font-semibold">Employee</th>
                  <th className="px-4 py-3 text-right font-semibold">Gross</th>
                  <th className="px-4 py-3 text-right font-semibold">PF</th>
                  <th className="px-4 py-3 text-right font-semibold">ESI</th>
                  <th className="px-4 py-3 text-right font-semibold">PT</th>
                  <th className="px-4 py-3 text-right font-semibold">TDS</th>
                  <th className="px-4 py-3 text-right font-semibold">Net pay</th>
                  <th className="px-4 py-3 text-right font-semibold">CTC</th>
                  <th className="px-4 py-3"></th>
                </tr>
              </thead>
              <tbody className="divide-y divide-primary-100/70">
                {reg.payslips.map((p) => (
                  <tr key={p.employeeId} className="hover:bg-primary-50/40">
                    <td className="px-4 py-2.5 font-medium text-primary-900">{p.name}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-primary-900">{money(p.gross)}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-primary-500">{money(p.pf)}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-primary-500">{money(p.esi)}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-primary-500">{money(p.professionalTax)}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-primary-500">{money(p.tds)}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums font-semibold text-positive-700">{money(p.netPay)}</td>
                    <td className="px-4 py-2.5 text-right tabular-nums text-primary-600">{money(p.ctc)}</td>
                    <td className="px-4 py-2.5 text-right">
                      <button onClick={() => payrollService.remove(p.employeeId).then(load)} className="text-xs text-primary-400 hover:text-negative-600">Delete</button>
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
