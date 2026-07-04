import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Reveal } from '@/components/ui/Reveal'
import {
  complianceService,
  ComplianceDueItem,
  ComplianceCategory,
} from '@/services/api/compliance.service'

const RANGES = [
  { label: '30 days', days: 30 },
  { label: '90 days', days: 90 },
  { label: '6 months', days: 180 },
]

const categoryStyles: Record<ComplianceCategory, string> = {
  GST: 'bg-primary-100 text-primary-700',
  TDS: 'bg-gold-100 text-gold-700',
  INCOME_TAX: 'bg-positive-50 text-positive-700',
  ROC: 'bg-negative-50 text-negative-600',
  PAYROLL: 'bg-warning-50 text-warning-600',
}

const categoryLabel: Record<ComplianceCategory, string> = {
  GST: 'GST',
  TDS: 'TDS',
  INCOME_TAX: 'Income Tax',
  ROC: 'ROC / MCA',
  PAYROLL: 'Payroll',
}

function urgency(days: number): string {
  if (days <= 7) return 'bg-negative-500 text-white'
  if (days <= 30) return 'bg-warning-500 text-white'
  return 'bg-primary-100 text-primary-600'
}

function countdown(days: number): string {
  if (days <= 0) return 'Due today'
  if (days === 1) return 'Tomorrow'
  return `in ${days} days`
}

function monthLabel(iso: string): string {
  return new Date(iso + 'T00:00:00').toLocaleDateString(undefined, { month: 'long', year: 'numeric' })
}

function dayLabel(iso: string): string {
  return new Date(iso + 'T00:00:00').toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short' })
}

export function CompliancePage() {
  const [days, setDays] = useState(90)
  const [items, setItems] = useState<ComplianceDueItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    complianceService
      .calendar(days)
      .then((r) => { if (active) { setItems(r); setError('') } })
      .catch(() => { if (active) setError('Failed to load the compliance calendar.') })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [days])

  // Group by month for a calendar-like layout.
  const groups: { month: string; items: ComplianceDueItem[] }[] = []
  for (const item of items) {
    const m = monthLabel(item.dueDate)
    const last = groups[groups.length - 1]
    if (last && last.month === m) last.items.push(item)
    else groups.push({ month: m, items: [item] })
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Compliance Calendar</h1>
          <p className="mt-1 text-sm text-primary-500">
            Upcoming statutory due dates (India). You'll also get reminders 7 days before each.
          </p>
        </div>
        <div className="flex gap-1">
          {RANGES.map((r) => (
            <button
              key={r.days}
              onClick={() => setDays(r.days)}
              className={`rounded-md px-3 py-1.5 text-sm font-medium transition-colors ${
                days === r.days
                  ? 'bg-primary-600 text-white'
                  : 'bg-primary-100/60 text-primary-500 hover:text-primary-900'
              }`}
            >
              {r.label}
            </button>
          ))}
        </div>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : items.length === 0 ? (
        <Card>
          <EmptyState compact title="Nothing due" description="No statutory deadlines in this window." />
        </Card>
      ) : (
        <div className="space-y-6">
          {groups.map((group, gi) => (
            <Reveal key={group.month} delay={gi * 60}>
              <Card>
                <h2 className="mb-3 text-base font-semibold text-primary-800">{group.month}</h2>
                <ul className="divide-y divide-primary-100/70">
                  {group.items.map((item) => (
                    <li key={item.key + item.dueDate} className="flex items-center justify-between gap-3 py-3">
                      <div className="flex min-w-0 items-center gap-3">
                        <div className="flex w-12 shrink-0 flex-col items-center rounded-lg bg-primary-50 px-2 py-1 text-center">
                          <span className="text-sm font-bold text-primary-800">
                            {new Date(item.dueDate + 'T00:00:00').getDate()}
                          </span>
                          <span className="text-[10px] uppercase text-primary-400">
                            {new Date(item.dueDate + 'T00:00:00').toLocaleDateString(undefined, { month: 'short' })}
                          </span>
                        </div>
                        <div className="min-w-0">
                          <p className="truncate text-sm font-medium text-primary-900">{item.title}</p>
                          <div className="mt-0.5 flex items-center gap-2">
                            <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-semibold ${categoryStyles[item.category]}`}>
                              {categoryLabel[item.category]}
                            </span>
                            <span className="text-xs text-primary-400">{dayLabel(item.dueDate)}</span>
                          </div>
                        </div>
                      </div>
                      <span className={`shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold ${urgency(item.daysUntil)}`}>
                        {countdown(item.daysUntil)}
                      </span>
                    </li>
                  ))}
                </ul>
              </Card>
            </Reveal>
          ))}
        </div>
      )}
    </div>
  )
}
