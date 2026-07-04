import { useEffect, useState } from 'react'
import { Card } from '@/components/ui/Card'
import { Button } from '@/components/ui/Button'
import {
  notificationService,
  AppNotification,
  NotificationType,
} from '@/services/api/notification.service'

type Meta = { label: string; dot: string; chip: string }

const TYPE_META: Record<NotificationType, Meta> = {
  BUDGET_EXCEEDED: { label: 'Budget exceeded', dot: 'bg-negative-500', chip: 'bg-red-100 text-negative-700' },
  BUDGET_WARNING: { label: 'Budget alert', dot: 'bg-warning-500', chip: 'bg-amber-100 text-warning-600' },
  GOAL_ACHIEVED: { label: 'Goal achieved', dot: 'bg-positive-500', chip: 'bg-green-100 text-positive-700' },
  LOW_BALANCE: { label: 'Low balance', dot: 'bg-orange-500', chip: 'bg-orange-100 text-orange-700' },
  COMPLIANCE_DUE: { label: 'Filing due', dot: 'bg-primary-500', chip: 'bg-primary-100 text-primary-700' },
}

// Fallback so an unknown/new notification type can never crash the page.
const DEFAULT_META: Meta = { label: 'Alert', dot: 'bg-primary-400', chip: 'bg-primary-100 text-primary-600' }

function timeAgo(iso: string): string {
  const then = new Date(iso).getTime()
  const diff = Date.now() - then
  const mins = Math.floor(diff / 60000)
  if (mins < 1) return 'just now'
  if (mins < 60) return `${mins}m ago`
  const hrs = Math.floor(mins / 60)
  if (hrs < 24) return `${hrs}h ago`
  const days = Math.floor(hrs / 24)
  if (days < 7) return `${days}d ago`
  return new Date(iso).toLocaleDateString()
}

export function NotificationsPage() {
  const [items, setItems] = useState<AppNotification[]>([])
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)

  const load = async () => {
    setError(null)
    try {
      setItems(await notificationService.list())
    } catch {
      setError('Failed to load notifications.')
    }
  }

  useEffect(() => {
    void (async () => {
      setLoading(true)
      await load()
      setLoading(false)
    })()
  }, [])

  const handleRefresh = async () => {
    setRefreshing(true)
    setError(null)
    setNotice(null)
    try {
      const list = await notificationService.refresh()
      setItems(list)
      setNotice(
        list.length === 0
          ? 'All clear — no alerts right now. Your budgets, goals, and wallets all look healthy.'
          : `Checked just now — you have ${list.length} active alert${list.length === 1 ? '' : 's'}.`,
      )
    } catch {
      setError('Failed to check for alerts.')
    } finally {
      setRefreshing(false)
    }
  }

  const handleMarkRead = async (n: AppNotification) => {
    if (n.read) return
    setItems((prev) => prev.map((x) => (x.id === n.id ? { ...x, read: true } : x)))
    try {
      await notificationService.markRead(n.id)
    } catch {
      void load()
    }
  }

  const handleMarkAll = async () => {
    setItems((prev) => prev.map((x) => ({ ...x, read: true })))
    try {
      await notificationService.markAllRead()
    } catch {
      void load()
    }
  }

  const handleDelete = async (n: AppNotification) => {
    setItems((prev) => prev.filter((x) => x.id !== n.id))
    try {
      await notificationService.remove(n.id)
    } catch {
      void load()
    }
  }

  const unread = items.filter((x) => !x.read).length

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-primary-900">Notifications</h1>
          <p className="mt-1 text-sm text-primary-500">
            Alerts from your budgets, goals, and wallets.
            {unread > 0 && <span className="ml-1 font-medium text-primary-600">{unread} unread</span>}
          </p>
        </div>
        <div className="flex gap-2">
          {unread > 0 && (
            <Button variant="secondary" onClick={handleMarkAll}>
              Mark all read
            </Button>
          )}
          <Button onClick={handleRefresh} loading={refreshing}>
            Check for alerts
          </Button>
        </div>
      </div>

      {error && (
        <Card className="border-negative-500/30 bg-negative-50/80">
          <p className="text-sm text-negative-700">{error}</p>
        </Card>
      )}

      {notice && (
        <Card className="border-primary-500/20 bg-primary-50/80">
          <p className="text-sm text-primary-700">{notice}</p>
        </Card>
      )}

      {loading ? (
        <p className="text-sm text-primary-400">Loading notifications…</p>
      ) : items.length === 0 ? (
        <Card>
          <p className="text-sm text-primary-400">
            No notifications. Click “Check for alerts” to scan your budgets, goals, and wallets.
          </p>
        </Card>
      ) : (
        <div className="space-y-2">
          {items.map((n) => {
            const meta = TYPE_META[n.type] ?? DEFAULT_META
            return (
              <Card
                key={n.id}
                className={`flex items-start gap-3 ${n.read ? '' : 'border-primary-200 bg-primary-50/40'}`}
              >
                <span className={`mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full ${meta.dot}`} />
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className={`rounded-full px-2 py-0.5 text-xs font-medium ${meta.chip}`}>
                      {meta.label}
                    </span>
                    <span className="text-xs text-primary-400">{timeAgo(n.createdAt)}</span>
                  </div>
                  <p className="mt-1 text-sm font-semibold text-primary-900">{n.title}</p>
                  <p className="text-sm text-primary-500">{n.message}</p>
                </div>
                <div className="flex shrink-0 gap-1">
                  {!n.read && (
                    <Button variant="ghost" size="sm" onClick={() => handleMarkRead(n)}>
                      Mark read
                    </Button>
                  )}
                  <Button variant="ghost" size="sm" className="!text-negative-600 hover:!bg-negative-50" onClick={() => handleDelete(n)}>
                    Dismiss
                  </Button>
                </div>
              </Card>
            )
          })}
        </div>
      )}
    </div>
  )
}
