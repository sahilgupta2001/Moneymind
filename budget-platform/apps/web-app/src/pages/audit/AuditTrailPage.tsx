import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { EmptyState } from '@/components/ui/EmptyState'
import { Reveal } from '@/components/ui/Reveal'
import { auditService, AuditLogEntry } from '@/services/api/audit.service'

const actionStyle: Record<string, string> = {
  TRANSACTION_CREATED: 'bg-positive-50 text-positive-700',
  TRANSACTION_UPDATED: 'bg-warning-50 text-warning-600',
  TRANSACTION_DELETED: 'bg-negative-50 text-negative-600',
}

function actionLabel(eventType: string): string {
  return eventType.replace('TRANSACTION_', '').toLowerCase()
}

function when(iso: string): string {
  return new Date(iso).toLocaleString(undefined, {
    day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit',
  })
}

export function AuditTrailPage() {
  const [rows, setRows] = useState<AuditLogEntry[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    auditService
      .list(200)
      .then((r) => { if (active) { setRows(r); setError('') } })
      .catch(() => { if (active) setError('Failed to load the audit trail.') })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold text-primary-900">Audit Trail</h1>
        <p className="mt-1 text-sm text-primary-500">
          An append-only record of every change to your books — kept for compliance (Rule 11(g)).
        </p>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {loading ? (
        <Card><p className="text-sm text-primary-400">Loading…</p></Card>
      ) : rows.length === 0 ? (
        <Card>
          <EmptyState compact title="No activity yet" description="Changes to transactions will be recorded here automatically." />
        </Card>
      ) : (
        <Card padding={false}>
          <ul className="divide-y divide-primary-100/70">
            {rows.map((r, i) => (
              <Reveal key={r.id} delay={Math.min(i, 8) * 30}>
                <li className="flex items-center justify-between gap-3 px-5 py-3">
                  <div className="flex min-w-0 items-center gap-3">
                    <span className={`inline-flex shrink-0 items-center rounded-full px-2 py-0.5 text-[10px] font-semibold uppercase ${actionStyle[r.eventType] ?? 'bg-primary-100 text-primary-600'}`}>
                      {actionLabel(r.eventType)}
                    </span>
                    <div className="min-w-0">
                      <p className="truncate text-sm text-primary-900">{r.summary ?? r.eventType}</p>
                      <p className="text-xs text-primary-400">
                        {r.entityType}{r.entityId != null ? ` #${r.entityId}` : ''}
                      </p>
                    </div>
                  </div>
                  <span className="shrink-0 text-xs text-primary-400 tabular-nums">{when(r.createdAt)}</span>
                </li>
              </Reveal>
            ))}
          </ul>
        </Card>
      )}
    </div>
  )
}
